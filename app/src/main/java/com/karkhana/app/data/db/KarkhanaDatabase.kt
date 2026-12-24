package com.karkhana.app.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        PaymentEntity::class
    ],
    version = 1,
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

    companion object {
        const val DB_NAME = "karkhana.db"

        @Volatile
        private var INSTANCE: KarkhanaDatabase? = null

        fun get(context: Context): KarkhanaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun build(appContext: Context): KarkhanaDatabase {
            return Room.databaseBuilder(appContext, KarkhanaDatabase::class.java, DB_NAME)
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
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
