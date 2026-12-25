package com.karkhana.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SiteDao {
    @Query("SELECT * FROM sites ORDER BY isGodown ASC, CASE status WHEN 'ACTIVE' THEN 0 WHEN 'ON_HOLD' THEN 1 ELSE 2 END, createdAt DESC")
    fun observeAll(): Flow<List<SiteEntity>>

    @Query("SELECT * FROM sites WHERE isGodown = 1 LIMIT 1")
    suspend fun getGodown(): SiteEntity?

    @Query("SELECT * FROM sites WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SiteEntity?

    @Insert
    suspend fun insert(site: SiteEntity): Long

    @Update
    suspend fun update(site: SiteEntity)

    @Delete
    suspend fun delete(site: SiteEntity)
}

@Dao
interface WorkerDao {
    @Query("SELECT * FROM workers ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WorkerEntity?

    @Insert
    suspend fun insert(worker: WorkerEntity): Long

    @Update
    suspend fun update(worker: WorkerEntity)

    @Delete
    suspend fun delete(worker: WorkerEntity)
}

@Dao
interface WageRateDao {
    @Query("SELECT * FROM wage_rates ORDER BY effectiveFrom DESC, id DESC")
    fun observeAll(): Flow<List<WageRateEntity>>

    @Query("SELECT * FROM wage_rates WHERE workerId = :workerId ORDER BY effectiveFrom DESC, id DESC")
    fun observeForWorker(workerId: Long): Flow<List<WageRateEntity>>

    @Query("SELECT * FROM wage_rates WHERE workerId = :workerId AND effectiveFrom <= :date ORDER BY effectiveFrom DESC, id DESC LIMIT 1")
    suspend fun getEffectiveRateOn(workerId: Long, date: String): WageRateEntity?

    @Query("SELECT * FROM wage_rates WHERE workerId = :workerId ORDER BY effectiveFrom DESC, id DESC LIMIT 1")
    suspend fun getLatestRate(workerId: Long): WageRateEntity?

    @Query("SELECT * FROM wage_rates WHERE workerId = :workerId ORDER BY effectiveFrom ASC, id ASC LIMIT 1")
    suspend fun getEarliestRate(workerId: Long): WageRateEntity?

    @Insert
    suspend fun insert(rate: WageRateEntity): Long

    @Delete
    suspend fun delete(rate: WageRateEntity)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY date DESC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE workerId = :workerId AND date = :date LIMIT 1")
    suspend fun getForWorkerDate(workerId: Long, date: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE workerId = :workerId AND date >= :fromDate")
    suspend fun getForWorkerFromDate(workerId: Long, fromDate: String): List<AttendanceEntity>

    @Query("SELECT COUNT(*) FROM attendance WHERE siteId = :siteId")
    suspend fun countForSite(siteId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AttendanceEntity): Long

    @Update
    suspend fun update(entry: AttendanceEntity)

    @Query("DELETE FROM attendance WHERE workerId = :workerId AND date = :date")
    suspend fun deleteForWorkerDate(workerId: Long, date: String)
}

@Dao
interface MachineDao {
    @Query("SELECT * FROM machines ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<MachineEntity>>

    @Query("SELECT * FROM machines WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MachineEntity?

    @Query("SELECT * FROM machines WHERE currentSiteId = :siteId")
    suspend fun getForSite(siteId: Long): List<MachineEntity>

    @Insert
    suspend fun insert(machine: MachineEntity): Long

    @Update
    suspend fun update(machine: MachineEntity)

    @Query("UPDATE machines SET currentSiteId = :toSiteId WHERE currentSiteId = :fromSiteId")
    suspend fun moveAllFromSite(fromSiteId: Long, toSiteId: Long)

    @Delete
    suspend fun delete(machine: MachineEntity)
}

@Dao
interface MachineTransferDao {
    @Query("SELECT * FROM machine_transfers ORDER BY movedAt DESC")
    fun observeAll(): Flow<List<MachineTransferEntity>>

    @Insert
    suspend fun insert(transfer: MachineTransferEntity): Long
}

@Dao
interface ConsumableDao {
    @Query("SELECT * FROM consumables ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ConsumableEntity>>

    @Query("SELECT COUNT(*) FROM consumables WHERE siteId = :siteId")
    suspend fun countForSite(siteId: Long): Int

    @Insert
    suspend fun insert(consumable: ConsumableEntity): Long

    @Update
    suspend fun update(consumable: ConsumableEntity)

    @Delete
    suspend fun delete(consumable: ConsumableEntity)
}

@Dao
interface ConsumableLogDao {
    @Query("SELECT * FROM consumable_logs ORDER BY loggedAt DESC")
    fun observeAll(): Flow<List<ConsumableLogEntity>>

    @Insert
    suspend fun insert(log: ConsumableLogEntity): Long

    @Update
    suspend fun update(log: ConsumableLogEntity)

    @Delete
    suspend fun delete(log: ConsumableLogEntity)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT COUNT(*) FROM payments WHERE siteId = :siteId")
    suspend fun countForSite(siteId: Long): Int

    @Insert
    suspend fun insert(payment: PaymentEntity): Long

    @Update
    suspend fun update(payment: PaymentEntity)

    @Delete
    suspend fun delete(payment: PaymentEntity)
}

@Dao
interface SitePhotoDao {
    @Query("SELECT * FROM site_photos ORDER BY takenAt DESC, id DESC")
    fun observeAll(): Flow<List<SitePhotoEntity>>

    @Query("SELECT * FROM site_photos WHERE siteId = :siteId")
    suspend fun getForSite(siteId: Long): List<SitePhotoEntity>

    @Insert
    suspend fun insert(photo: SitePhotoEntity): Long

    @Delete
    suspend fun delete(photo: SitePhotoEntity)
}
