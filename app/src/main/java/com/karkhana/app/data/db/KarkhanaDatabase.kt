package com.karkhana.app.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SiteEntity::class,
        WorkerEntity::class,
        WageRateEntity::class,
        AttendanceEntity::class,
        MachineEntity::class,
        MachineTransferEntity::class,
        ConsumableEntity::class,
        ConsumableLogEntity::class,
        PaymentEntity::class,
        SitePhotoEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class KarkhanaDatabase : RoomDatabase() {
    abstract fun siteDao(): SiteDao
    abstract fun workerDao(): WorkerDao
    abstract fun wageRateDao(): WageRateDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun machineDao(): MachineDao
    abstract fun machineTransferDao(): MachineTransferDao
    abstract fun consumableDao(): ConsumableDao
    abstract fun consumableLogDao(): ConsumableLogDao
    abstract fun paymentDao(): PaymentDao
    abstract fun sitePhotoDao(): SitePhotoDao

    companion object {
        const val DB_NAME = "karkhana.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `site_photos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `siteId` INTEGER NOT NULL,
                        `photoPath` TEXT NOT NULL,
                        `caption` TEXT NOT NULL,
                        `takenAt` INTEGER NOT NULL,
                        FOREIGN KEY(`siteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_site_photos_siteId` ON `site_photos` (`siteId`)")
            }
        }

        val dbLock = Any()

        @Volatile
        private var INSTANCE: KarkhanaDatabase? = null

        fun get(context: Context): KarkhanaDatabase {
            return INSTANCE ?: synchronized(dbLock) {
                INSTANCE ?: build(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun build(appContext: Context): KarkhanaDatabase {
            return Room.databaseBuilder(appContext, KarkhanaDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        val values = ContentValues().apply {
                            put("name", "Godown / Store")
                            put("location", "Main Workshop")
                            put("clientName", "")
                            put("clientPhone", "")
                            put("workType", "Equipment Store")
                            put("status", SiteStatus.ACTIVE)
                            put("notes", "Permanent storage location for machines")
                            put("isGodown", 1)
                            put("createdAt", System.currentTimeMillis())
                        }
                        db.insert("sites", SQLiteDatabase.CONFLICT_IGNORE, values)
                    }
                })
                .setJournalMode(JournalMode.TRUNCATE) // Single clean DB file makes ZIP backup/restore rock solid
                .build()
        }

        fun closeAndReset() {
            synchronized(dbLock) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
