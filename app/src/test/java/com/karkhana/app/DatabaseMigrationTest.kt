package com.karkhana.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.karkhana.app.data.db.KarkhanaDatabase
import com.karkhana.app.data.db.SitePhotoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationTest {

    private lateinit var context: Context
    private val dbName = "migration_test_v1_to_v2.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration1To2MatchesRoomEntitySchemaExactly() = runBlocking {
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v1 SQLite DB containing all v1 tables (everything except site_photos)
        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `sites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `location` TEXT NOT NULL, `clientName` TEXT NOT NULL, `clientPhone` TEXT NOT NULL, `workType` TEXT NOT NULL, `status` TEXT NOT NULL, `notes` TEXT NOT NULL, `photoPath` TEXT, `isGodown` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
            )
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `workers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `roleTag` TEXT NOT NULL, `photoPath` TEXT, `currentSiteId` INTEGER, `isActive` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`currentSiteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_workers_currentSiteId` ON `workers` (`currentSiteId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `wage_rates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `dailyRatePaise` INTEGER NOT NULL, `effectiveFrom` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_wage_rates_workerId` ON `wage_rates` (`workerId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `attendance` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `siteId` INTEGER NOT NULL, `date` TEXT NOT NULL, `status` TEXT NOT NULL, `rateSnapshotPaise` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`siteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)"
            )
            rawDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_attendance_workerId_date` ON `attendance` (`workerId`, `date`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_siteId` ON `attendance` (`siteId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_date` ON `attendance` (`date`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `machines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `typeTag` TEXT NOT NULL, `serialNo` TEXT NOT NULL, `state` TEXT NOT NULL, `currentSiteId` INTEGER NOT NULL, `photoPath` TEXT, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`currentSiteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_machines_currentSiteId` ON `machines` (`currentSiteId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `machine_transfers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `machineId` INTEGER NOT NULL, `fromSiteId` INTEGER, `toSiteId` INTEGER, `stateAtMove` TEXT NOT NULL, `note` TEXT NOT NULL, `photoPath` TEXT, `movedAt` INTEGER NOT NULL, FOREIGN KEY(`machineId`) REFERENCES `machines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`fromSiteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`toSiteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_machine_transfers_machineId` ON `machine_transfers` (`machineId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_machine_transfers_fromSiteId` ON `machine_transfers` (`fromSiteId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_machine_transfers_toSiteId` ON `machine_transfers` (`toSiteId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `consumables` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `siteId` INTEGER NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`siteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_consumables_siteId` ON `consumables` (`siteId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `siteId` INTEGER NOT NULL, `workerId` INTEGER, `direction` TEXT NOT NULL, `category` TEXT NOT NULL, `amountPaise` INTEGER NOT NULL, `mode` TEXT NOT NULL, `partyName` TEXT NOT NULL, `partyNumber` TEXT NOT NULL, `paidByTag` TEXT NOT NULL, `refNote` TEXT NOT NULL, `receiptPhotoPath` TEXT, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`siteId`) REFERENCES `sites`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_siteId` ON `payments` (`siteId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_workerId` ON `payments` (`workerId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_date` ON `payments` (`date`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `consumable_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `consumableId` INTEGER NOT NULL, `direction` TEXT NOT NULL, `qty` REAL NOT NULL, `linkedPaymentId` INTEGER, `note` TEXT NOT NULL, `loggedAt` INTEGER NOT NULL, FOREIGN KEY(`consumableId`) REFERENCES `consumables`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`linkedPaymentId`) REFERENCES `payments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_logs_consumableId` ON `consumable_logs` (`consumableId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_logs_linkedPaymentId` ON `consumable_logs` (`linkedPaymentId`)")
            rawDb.execSQL(
                "INSERT INTO `sites` (`name`,`location`,`clientName`,`clientPhone`,`workType`,`status`,`notes`,`photoPath`,`isGodown`,`createdAt`) VALUES ('Old Site','Delhi','','','Welding','ACTIVE','',NULL,0,1700000000000)"
            )
            rawDb.version = 1
        } finally {
            rawDb.close()
        }

        // Open with Room v2 + MIGRATION_1_2: previously threw IllegalStateException due to DEFAULT '' mismatch!
        val migratedDb = Room.databaseBuilder(context, KarkhanaDatabase::class.java, dbName)
            .addMigrations(KarkhanaDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val sites = migratedDb.siteDao().observeAll().first()
            assertEquals(1, sites.size)
            assertEquals("Old Site", sites.first().name)
            val photoId = migratedDb.sitePhotoDao().insert(
                SitePhotoEntity(siteId = sites.first().id, photoPath = "work_1.jpg", caption = "Beam")
            )
            assertTrue(photoId > 0L)
            assertEquals(1, migratedDb.sitePhotoDao().observeAll().first().size)
        } finally {
            migratedDb.close()
        }
    }
}
