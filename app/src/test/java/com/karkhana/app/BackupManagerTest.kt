package com.karkhana.app

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.karkhana.app.data.db.*
import com.karkhana.app.data.repository.KarkhanaRepository
import com.karkhana.app.util.BackupManager
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        KarkhanaDatabase.closeAndReset()
        context.deleteDatabase(KarkhanaDatabase.DB_NAME)
        PhotoStore.photosDir(context).listFiles()?.forEach { it.delete() }
        File(context.cacheDir, "exports").deleteRecursively()
    }

    @After
    fun tearDown() {
        KarkhanaDatabase.closeAndReset()
        context.deleteDatabase(KarkhanaDatabase.DB_NAME)
        PhotoStore.photosDir(context).listFiles()?.forEach { it.delete() }
        File(context.cacheDir, "exports").deleteRecursively()
    }

    @Test
    fun zipRoundTripExportWipeRestorePreservesAllRowsAndPhotos() = runBlocking {
        val db = KarkhanaDatabase.get(context)
        val repo = KarkhanaRepository(context, db)
        val siteId = repo.saveSite(SiteEntity(name = "Highway Bridge", location = "Pune"))
        val workerId = repo.saveWorker(null, "Vikram", "9999999999", "Welder", "worker_1.jpg", siteId, 85_000L, "2026-12-01")
        repo.setAttendance(workerId, siteId, "2026-12-12", AttendanceStatus.PRESENT)
        val machineId = repo.saveMachine(null, "Cutter X", "Cut-off Saw", "CX-1", MachineState.WORKING, siteId, null, "OK")
        val consId = repo.saveConsumable(siteId, "Cutting Disk", "pcs")
        val cons = repo.consumablesFlow.first().single { it.id == consId }
        repo.logConsumableMovement(cons, ConsumableDirection.ADDED, 25.0, "Box", 125_000L)

        val photoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4)
        File(PhotoStore.photosDir(context), "worker_1.jpg").writeBytes(photoBytes)

        val zipFile = BackupManager.exportBackupZip(context, db)
        assertTrue(zipFile.exists() && zipFile.length() > 0L)
        ZipFile(zipFile).use { zf ->
            val names = zf.entries().toList().map { it.name }
            assertTrue(names.contains("manifest.json"))
            assertTrue(names.contains("karkhana.db"))
            assertTrue(names.contains("photos/worker_1.jpg"))
        }

        // Wipe DB and photos completely
        KarkhanaDatabase.closeAndReset()
        val dbPath = context.getDatabasePath(KarkhanaDatabase.DB_NAME)
        dbPath.delete()
        File(dbPath.absolutePath + "-wal").delete()
        File(dbPath.absolutePath + "-shm").delete()
        File(dbPath.absolutePath + "-journal").delete()
        PhotoStore.photosDir(context).listFiles()?.forEach { it.delete() }
        assertEquals(0, PhotoStore.photosDir(context).listFiles()?.size ?: 0)

        val restored = BackupManager.restoreFromZipUri(context, Uri.fromFile(zipFile))
        assertTrue("Restore should succeed", restored)

        val db2 = KarkhanaDatabase.get(context)
        val repo2 = KarkhanaRepository(context, db2)
        assertEquals(2, repo2.sitesFlow.first().size) // Godown + Highway Bridge
        assertEquals("Vikram", db2.workerDao().getById(workerId)!!.name)
        assertEquals(85_000L, db2.attendanceDao().getForWorkerDate(workerId, "2026-12-12")!!.rateSnapshotPaise)
        assertEquals("Cutter X", db2.machineDao().getById(machineId)!!.name)
        assertEquals(1, repo2.machineTransfersFlow.first().size)
        assertEquals(1, repo2.consumablesFlow.first().size)
        assertEquals(1, repo2.consumableLogsFlow.first().size)
        assertEquals(1, repo2.paymentsFlow.first().size)
        assertArrayEquals(photoBytes, File(PhotoStore.photosDir(context), "worker_1.jpg").readBytes())
    }

    @Test
    fun rejectsMissingWrongAndMalformedManifestWithoutWipingDb() = runBlocking {
        val db = KarkhanaDatabase.get(context)
        val repo = KarkhanaRepository(context, db)
        repo.saveSite(SiteEntity(name = "Existing Live Site"))

        val fakeDbBytes = "SQLite format 3\u0000dummy".toByteArray()

        // 1. Missing manifest
        val noManifest = createZip("no_manifest.zip", mapOf("karkhana.db" to fakeDbBytes))
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(noManifest)))

        // 2. Wrong app manifest
        val wrongApp = createZip(
            "wrong_app.zip",
            mapOf(
                "manifest.json" to """{"app":"other_app","version":1}""".toByteArray(),
                "karkhana.db" to fakeDbBytes
            )
        )
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(wrongApp)))

        // 3. Malformed JSON manifest
        val badJson = createZip(
            "bad_json.zip",
            mapOf(
                "manifest.json" to "{broken".toByteArray(),
                "karkhana.db" to fakeDbBytes
            )
        )
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(badJson)))

        // Existing DB must remain intact
        assertEquals(2, repo.sitesFlow.first().size)
    }

    @Test
    fun rejectsZipSlipTraversalEntries() = runBlocking {
        val sentinelOutside = File(context.cacheDir, "zip_slip_evil.txt")
        sentinelOutside.delete()
        val evilPhotoOutside = File(context.filesDir, "evil_photo.jpg")
        evilPhotoOutside.delete()

        val zip = createZip(
            "zip_slip.zip",
            mapOf(
                "../../zip_slip_evil.txt" to "pwned".toByteArray(),
                "photos/../../evil_photo.jpg" to "pwned".toByteArray(),
                "../karkhana.db" to "pwned".toByteArray()
            )
        )
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(zip)))
        assertFalse("Zip-slip wrote outside cacheDir!", sentinelOutside.exists())
        assertFalse("Zip-slip wrote outside photosDir!", evilPhotoOutside.exists())
    }

    @Test
    fun rejectsCorruptAndEmptyZipsAndEmptyDb() = runBlocking {
        val notAZip = File(context.cacheDir, "not_a_zip.zip").apply { writeText("totally corrupt garbage") }
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(notAZip)))

        val emptyZip = createZip("empty.zip", emptyMap())
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(emptyZip)))

        val emptyDbZip = createZip(
            "empty_db.zip",
            mapOf(
                "manifest.json" to """{"app":"karkhana","version":1}""".toByteArray(),
                "karkhana.db" to ByteArray(0)
            )
        )
        assertFalse(BackupManager.restoreFromZipUri(context, Uri.fromFile(emptyDbZip)))
    }

    @Test
    fun rejectsCorruptNonSqliteDatabasePayloadBeforeOverwritingLiveDb() = runBlocking {
        val db = KarkhanaDatabase.get(context)
        val repo = KarkhanaRepository(context, db)
        repo.saveSite(SiteEntity(name = "Precious Live Site"))

        val corruptPayloadZip = createZip(
            "corrupt_db_payload.zip",
            mapOf(
                "manifest.json" to """{"app":"karkhana","version":1}""".toByteArray(),
                "karkhana.db" to "THIS IS NOT A SQLITE DATABASE".toByteArray()
            )
        )
        val result = BackupManager.restoreFromZipUri(context, Uri.fromFile(corruptPayloadZip))
        assertFalse(
            "P0 CORRUPTION: BackupManager accepted non-SQLite garbage as karkhana.db and overwrote live DB!",
            result
        )
    }

    @Test
    fun rejectsUnsupportedFutureManifestVersion() = runBlocking {
        val db = KarkhanaDatabase.get(context)
        val validZip = BackupManager.exportBackupZip(context, db)
        val entries = mutableMapOf<String, ByteArray>()
        ZipFile(validZip).use { zf ->
            zf.entries().toList().forEach { e ->
                entries[e.name] = zf.getInputStream(e).readBytes()
            }
        }
        entries["manifest.json"] = """{"app":"karkhana","version":999}""".toByteArray()
        val futureZip = createZip("future_ver.zip", entries)
        val result = BackupManager.restoreFromZipUri(context, Uri.fromFile(futureZip))
        assertFalse("BackupManager never validates manifest version field!", result)
    }

    @Test
    fun backupRoundTripsPrefsJsonAndLegacyBackupClearsIdBoundPrefs() = runBlocking {
        val prefs = com.karkhana.app.data.prefs.AppPrefs(context)
        context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        prefs.setLang(com.karkhana.app.ui.strings.AppLang.HI)
        prefs.setThemeMode(com.karkhana.app.data.prefs.AppThemeMode.SUNLIGHT)
        prefs.addRoleTag("Fabricator")
        prefs.togglePinnedSite(7L)
        prefs.setSiteOrderIds(listOf(7L, 3L))
        prefs.togglePinnedPhoto(4L)
        prefs.setTempWorker(8L, true)

        val db = KarkhanaDatabase.get(context)
        val zipWithPrefs = BackupManager.exportBackupZip(context, db)
        ZipFile(zipWithPrefs).use { zf ->
            assertTrue("Backup ZIP should contain prefs.json", zf.getEntry("prefs.json") != null)
        }

        // Wipe prefs, restore ZIP with prefs.json
        context.getSharedPreferences("karkhana_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        assertTrue(BackupManager.restoreFromZipUri(context, Uri.fromFile(zipWithPrefs)))
        assertEquals(com.karkhana.app.ui.strings.AppLang.HI, prefs.getLang())
        assertEquals(com.karkhana.app.data.prefs.AppThemeMode.SUNLIGHT, prefs.getThemeMode())
        assertTrue(prefs.getRoleTags().contains("Fabricator"))
        assertEquals(setOf(7L), prefs.getPinnedSiteIds())
        assertEquals(setOf(8L), prefs.getTempWorkerIds())

        // Build legacy v1 ZIP without prefs.json and verify ID-bound prefs get cleared
        val legacyEntries = mutableMapOf<String, ByteArray>()
        ZipFile(zipWithPrefs).use { zf ->
            zf.entries().toList().forEach { e ->
                if (e.name != "prefs.json") {
                    legacyEntries[e.name] = zf.getInputStream(e).readBytes()
                }
            }
        }
        val legacyZip = createZip("legacy_no_prefs.zip", legacyEntries)
        assertTrue(BackupManager.restoreFromZipUri(context, Uri.fromFile(legacyZip)))
        assertEquals(com.karkhana.app.ui.strings.AppLang.HI, prefs.getLang())
        assertTrue(prefs.getPinnedSiteIds().isEmpty())
        assertTrue(prefs.getSiteOrderIds().isEmpty())
        assertTrue(prefs.getPinnedPhotoIds().isEmpty())
        assertTrue(prefs.getTempWorkerIds().isEmpty())
        assertTrue(prefs.getRecycleBin().isEmpty())
    }

    private fun createZip(name: String, entries: Map<String, ByteArray>): File {
        val f = File(context.cacheDir, name)
        ZipOutputStream(FileOutputStream(f)).use { zos ->
            for ((entryName, bytes) in entries) {
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return f
    }
}
