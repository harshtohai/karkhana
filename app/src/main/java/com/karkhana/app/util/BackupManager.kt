package com.karkhana.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.karkhana.app.KarkhanaApp
import com.karkhana.app.data.db.KarkhanaDatabase
import com.karkhana.app.data.prefs.AppPrefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Exports/Restores a single .zip containing:
 *  - manifest.json (schema version & timestamp)
 *  - prefs.json (allowlisted app settings, tags, rates, pins, order, temp workers, recycle bin)
 *  - karkhana.db (consistent single-file SQLite database in TRUNCATE journal mode)
 *  - photos/<file>.jpg (all compressed worker/machine/receipt photos)
 */
object BackupManager {
    private const val TAG = "BackupManager"
    private const val MANIFEST_NAME = "manifest.json"
    private const val PREFS_ENTRY = "prefs.json"
    private const val DB_ENTRY = "karkhana.db"
    private const val PHOTOS_PREFIX = "photos/"
    private const val CURRENT_BACKUP_VERSION = 1

    private const val MAX_ENTRIES = 5_000
    private const val MAX_MANIFEST_BYTES = 100L * 1024L
    private const val MAX_PREFS_BYTES = 2L * 1024L * 1024L
    private const val MAX_ENTRY_BYTES = 64L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 256L * 1024L * 1024L

    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val backupMutex = Mutex()

    suspend fun exportBackupZip(context: Context, db: KarkhanaDatabase): File =
        backupMutex.withLock {
            withContext(Dispatchers.IO) {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val fileName = "karkhana_backup_${DateUtil.backupTimestamp()}.zip"
                val outZip = File(exportDir, fileName)
                val tmpZip = File(exportDir, "$fileName.tmp")
                val tmpDbSnapshot = File(exportDir, "$fileName.db.tmp")
                val dbFile = context.getDatabasePath(KarkhanaDatabase.DB_NAME)

                try {
                    // Snapshot DB quickly inside an exclusive transaction, then release lock before streaming to ZIP.
                    val sqlDb = db.openHelper.writableDatabase
                    sqlDb.beginTransaction()
                    try {
                        if (!dbFile.exists() || dbFile.length() == 0L) {
                            throw IllegalStateException("Database file not found: $dbFile")
                        }
                        dbFile.copyTo(tmpDbSnapshot, overwrite = true)
                    } finally {
                        sqlDb.endTransaction()
                    }

                    val prefsJson = AppPrefs(context).exportPrefsJson()

                    ZipOutputStream(BufferedOutputStream(FileOutputStream(tmpZip))).use { zos ->
                        val manifest = JSONObject().apply {
                            put("app", "karkhana")
                            put("version", CURRENT_BACKUP_VERSION)
                            put("hasPrefs", true)
                            put("exportedAt", System.currentTimeMillis())
                            put("date", DateUtil.todayIso())
                        }
                        zos.putNextEntry(ZipEntry(MANIFEST_NAME))
                        zos.write(manifest.toString().toByteArray(Charsets.UTF_8))
                        zos.closeEntry()

                        zos.putNextEntry(ZipEntry(PREFS_ENTRY))
                        zos.write(prefsJson.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()

                        zos.putNextEntry(ZipEntry(DB_ENTRY))
                        FileInputStream(tmpDbSnapshot).use { it.copyTo(zos) }
                        zos.closeEntry()

                        val photoDir = PhotoStore.photosDir(context)
                        photoDir.listFiles()?.filter { it.isFile }?.forEach { photo ->
                            zos.putNextEntry(ZipEntry("$PHOTOS_PREFIX${photo.name}"))
                            FileInputStream(photo).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                    if (!tmpZip.renameTo(outZip)) {
                        tmpZip.copyTo(outZip, overwrite = true)
                        tmpZip.delete()
                    }
                    outZip
                } catch (ce: CancellationException) {
                    tmpZip.delete()
                    throw ce
                } catch (e: Exception) {
                    tmpZip.delete()
                    throw e
                } finally {
                    tmpDbSnapshot.delete()
                }
            }
        }

    fun shareZip(context: Context, file: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Karkhana Backup")
            if (context !is android.app.Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No app available to share backup ZIP", e)
            false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to share backup ZIP", e)
            false
        }
    }

    suspend fun restoreFromZipUri(context: Context, uri: Uri): Boolean =
        backupMutex.withLock {
            withContext(Dispatchers.IO) {
                val tempDir = File(context.cacheDir, "restore_tmp_${System.currentTimeMillis()}").apply { mkdirs() }
                var dbClosedForSwap = false
                val targetDb = context.getDatabasePath(KarkhanaDatabase.DB_NAME)
                val backupDb = File(tempDir, "live_prev.db")
                val photosDir = PhotoStore.photosDir(context)
                val backupPhotosDir = File(tempDir, "live_prev_photos")
                val appPrefs = AppPrefs(context)
                var prevPrefsJson: String? = null
                var prefsModified = false

                try {
                    var hasManifest = false
                    var hasDb = false
                    var restoredPrefsJson: String? = null
                    var entryCount = 0
                    var totalBytesRead = 0L

                    val tempPhotos = File(tempDir, "photos").apply { mkdirs() }
                    val tempPhotosCanonical = tempPhotos.canonicalFile
                    val tempDb = File(tempDir, DB_ENTRY)

                    context.contentResolver.openInputStream(uri)?.use { input ->
                        ZipInputStream(BufferedInputStream(input)).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                entryCount++
                                if (entryCount > MAX_ENTRIES) {
                                    Log.w(TAG, "Backup ZIP exceeded max entry count")
                                    return@withContext false
                                }
                                val name = entry.name
                                if (isSafeZipEntryName(name)) {
                                    when {
                                        name == MANIFEST_NAME && !entry.isDirectory -> {
                                            val baos = ByteArrayOutputStream()
                                            val n = copyLimited(zis, baos, MAX_MANIFEST_BYTES, MAX_TOTAL_BYTES - totalBytesRead)
                                            if (n < 0L) return@withContext false
                                            totalBytesRead += n
                                            val json = JSONObject(baos.toString("UTF-8"))
                                            val appOk = json.optString("app") == "karkhana"
                                            val versionOk = json.optInt("version", -1) == CURRENT_BACKUP_VERSION
                                            hasManifest = appOk && versionOk
                                        }
                                        name == PREFS_ENTRY && !entry.isDirectory -> {
                                            val baos = ByteArrayOutputStream()
                                            val n = copyLimited(zis, baos, MAX_PREFS_BYTES, MAX_TOTAL_BYTES - totalBytesRead)
                                            if (n < 0L) return@withContext false
                                            totalBytesRead += n
                                            restoredPrefsJson = baos.toString("UTF-8")
                                        }
                                        name == DB_ENTRY && !entry.isDirectory -> {
                                            val n = FileOutputStream(tempDb).use { fos ->
                                                copyLimited(zis, fos, MAX_ENTRY_BYTES, MAX_TOTAL_BYTES - totalBytesRead)
                                            }
                                            if (n < 0L) return@withContext false
                                            totalBytesRead += n
                                            hasDb = n >= SQLITE_MAGIC.size
                                        }
                                        name.startsWith(PHOTOS_PREFIX) && !entry.isDirectory -> {
                                            val rel = name.removePrefix(PHOTOS_PREFIX)
                                            if (rel.isNotBlank() && !rel.contains('/') && !rel.contains('\\')) {
                                                val dest = File(tempPhotos, rel).canonicalFile
                                                if (dest.parentFile == tempPhotosCanonical) {
                                                    val n = FileOutputStream(dest).use { fos ->
                                                        copyLimited(zis, fos, MAX_ENTRY_BYTES, MAX_TOTAL_BYTES - totalBytesRead)
                                                    }
                                                    if (n < 0L) return@withContext false
                                                    totalBytesRead += n
                                                }
                                            }
                                        }
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    } ?: return@withContext false

                    if (!hasManifest || !hasDb) return@withContext false
                    if (!isValidSqliteDatabase(tempDb)) return@withContext false

                    // Snapshot current live DB, photos, and prefs for rollback before touching them
                    targetDb.parentFile?.mkdirs()
                    if (targetDb.exists()) {
                        targetDb.copyTo(backupDb, overwrite = true)
                    }
                    backupPhotosDir.mkdirs()
                    photosDir.listFiles()?.filter { it.isFile }?.forEach { f ->
                        f.copyTo(File(backupPhotosDir, f.name), overwrite = true)
                    }
                    prevPrefsJson = appPrefs.exportPrefsJson()

                    // Hold DB lock across close, file swap, and photo swap so no thread reopens karkhana.db mid-swap.
                    synchronized(KarkhanaDatabase.dbLock) {
                        KarkhanaDatabase.closeAndReset()
                        (context.applicationContext as? KarkhanaApp)?.resetRepositoryCache()
                        PhotoStore.clearCache()
                        dbClosedForSwap = true

                        // Remove stale sidecars if any exist
                        deleteSidecars(targetDb)
                        val stagedTarget = File(targetDb.parentFile, "${targetDb.name}.restore_tmp")
                        tempDb.copyTo(stagedTarget, overwrite = true)
                        if (!stagedTarget.renameTo(targetDb)) {
                            stagedTarget.copyTo(targetDb, overwrite = true)
                            stagedTarget.delete()
                        }

                        // Swap photos
                        photosDir.listFiles()?.forEach { it.delete() }
                        tempPhotos.listFiles()?.filter { it.isFile }?.forEach { f ->
                            f.copyTo(File(photosDir, f.name), overwrite = true)
                        }
                    }

                    // Restore bundled prefs.json, or clear row-ID-bound prefs when restoring a legacy v1 backup.
                    val prefsPayload = restoredPrefsJson
                    if (prefsPayload != null) {
                        val ok = appPrefs.importPrefsJson(prefsPayload)
                        if (!ok) {
                            appPrefs.clearIdBoundPrefs()
                        }
                        prefsModified = true
                    } else {
                        appPrefs.clearIdBoundPrefs()
                        prefsModified = true
                    }
                    true
                } catch (ce: CancellationException) {
                    if (dbClosedForSwap) {
                        rollbackLiveData(targetDb, backupDb, photosDir, backupPhotosDir, appPrefs, if (prefsModified) prevPrefsJson else null)
                    }
                    throw ce
                } catch (e: Exception) {
                    Log.w(TAG, "Backup restore failed", e)
                    if (dbClosedForSwap) {
                        rollbackLiveData(targetDb, backupDb, photosDir, backupPhotosDir, appPrefs, if (prefsModified) prevPrefsJson else null)
                    }
                    false
                } finally {
                    tempDir.deleteRecursively()
                }
            }
        }

    private fun rollbackLiveData(
        targetDb: File,
        backupDb: File,
        photosDir: File,
        backupPhotosDir: File,
        appPrefs: AppPrefs,
        prevPrefsJson: String?
    ) {
        runCatching {
            synchronized(KarkhanaDatabase.dbLock) {
                deleteSidecars(targetDb)
                if (backupDb.exists()) {
                    backupDb.copyTo(targetDb, overwrite = true)
                }
                if (backupPhotosDir.exists()) {
                    photosDir.listFiles()?.forEach { it.delete() }
                    backupPhotosDir.listFiles()?.filter { it.isFile }?.forEach { f ->
                        f.copyTo(File(photosDir, f.name), overwrite = true)
                    }
                }
            }
            if (prevPrefsJson != null) {
                appPrefs.importPrefsJson(prevPrefsJson)
            }
        }
    }

    private fun isSafeZipEntryName(name: String): Boolean {
        if (name.isBlank()) return false
        if (name.contains("..") || name.contains('\\') || name.startsWith('/') || name.contains(':')) return false
        return true
    }

    private fun copyLimited(input: InputStream, output: OutputStream, maxEntryBytes: Long, maxRemainingTotal: Long): Long {
        val cap = minOf(maxEntryBytes, maxRemainingTotal)
        if (cap < 0L) return -1L
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > cap) return -1L
            output.write(buffer, 0, read)
        }
        return total
    }

    private fun isValidSqliteDatabase(dbFile: File): Boolean {
        if (!dbFile.exists() || dbFile.length() < SQLITE_MAGIC.size) return false
        val header = ByteArray(SQLITE_MAGIC.size)
        val read = runCatching {
            FileInputStream(dbFile).use { it.read(header) }
        }.getOrDefault(-1)
        if (read != SQLITE_MAGIC.size || !header.contentEquals(SQLITE_MAGIC)) return false

        var checkDb: SQLiteDatabase? = null
        return try {
            checkDb = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val ok = checkDb.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                cursor.moveToFirst() && cursor.getString(0).equals("ok", ignoreCase = true)
            }
            ok
        } catch (e: Exception) {
            Log.w(TAG, "Restored DB failed SQLite integrity check", e)
            false
        } finally {
            runCatching { checkDb?.close() }
            deleteSidecars(dbFile)
        }
    }

    private fun deleteSidecars(dbFile: File) {
        File(dbFile.absolutePath + "-wal").delete()
        File(dbFile.absolutePath + "-shm").delete()
        File(dbFile.absolutePath + "-journal").delete()
    }
}
