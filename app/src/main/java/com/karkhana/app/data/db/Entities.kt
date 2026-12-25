package com.karkhana.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object SiteStatus {
    const val ACTIVE = "ACTIVE"
    const val ON_HOLD = "ON_HOLD"
    const val COMPLETED = "COMPLETED"
    const val ARCHIVED = "ARCHIVED"
    val ALL = listOf(ACTIVE, ON_HOLD, COMPLETED)
}

object AttendanceStatus {
    const val PRESENT = "PRESENT"
    const val HALF_DAY = "HALF_DAY"
    const val ABSENT = "ABSENT"
}

object MachineState {
    const val WORKING = "WORKING"
    const val NEEDS_MAINTENANCE = "NEEDS_MAINTENANCE"
    const val UNDER_REPAIR = "UNDER_REPAIR"
    const val OUT_OF_ORDER = "OUT_OF_ORDER"
    val ALL = listOf(WORKING, NEEDS_MAINTENANCE, UNDER_REPAIR, OUT_OF_ORDER)
}

object PaymentDirection {
    const val IN = "IN"
    const val OUT = "OUT"
}

object PaymentCategory {
    const val CLIENT_RETURN = "CLIENT_RETURN"
    const val WORKER_ADVANCE = "WORKER_ADVANCE"
    const val WAGE_SETTLEMENT = "WAGE_SETTLEMENT"
    const val WORKER_BONUS = "WORKER_BONUS"
    const val WORKER_DEDUCTION = "WORKER_DEDUCTION"
    const val MATERIAL = "MATERIAL"
    const val TRANSPORT = "TRANSPORT"
    const val FOOD_MISC = "FOOD_MISC"
    const val MACHINE_REPAIR = "MACHINE_REPAIR"

    val ALL = listOf(
        CLIENT_RETURN,
        WORKER_ADVANCE,
        WAGE_SETTLEMENT,
        WORKER_BONUS,
        WORKER_DEDUCTION,
        MATERIAL,
        TRANSPORT,
        FOOD_MISC,
        MACHINE_REPAIR
    )

    fun directionFor(category: String): String =
        if (category == CLIENT_RETURN || category == WORKER_DEDUCTION) PaymentDirection.IN else PaymentDirection.OUT

    fun isWorkerPayment(category: String): Boolean =
        category == WORKER_ADVANCE ||
            category == WAGE_SETTLEMENT ||
            category == WORKER_BONUS ||
            category == WORKER_DEDUCTION
}

object PaymentMode {
    const val CASH = "CASH"
    const val UPI = "UPI"
    const val BANK = "BANK"
    const val CHEQUE = "CHEQUE"
    val ALL = listOf(CASH, UPI, BANK, CHEQUE)
}

object ConsumableDirection {
    const val ADDED = "ADDED"
    const val USED = "USED"
}

@Entity(tableName = "sites")
data class SiteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val workType: String = "",
    val status: String = SiteStatus.ACTIVE,
    val notes: String = "",
    val photoPath: String? = null,
    val isGodown: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workers",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["currentSiteId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("currentSiteId")]
)
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val roleTag: String = "Helper",
    val photoPath: String? = null,
    val currentSiteId: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wage_rates",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workerId")]
)
data class WageRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val dailyRatePaise: Long,
    val effectiveFrom: String, // YYYY-MM-DD
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["siteId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workerId", "date"], unique = true),
        Index("siteId"),
        Index("date")
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val siteId: Long,
    val date: String, // YYYY-MM-DD
    val status: String, // PRESENT | HALF_DAY | ABSENT
    val rateSnapshotPaise: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "machines",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["currentSiteId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("currentSiteId")]
)
data class MachineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val typeTag: String = "Welding Machine",
    val serialNo: String = "",
    val state: String = MachineState.WORKING,
    val currentSiteId: Long,
    val photoPath: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "machine_transfers",
    foreignKeys = [
        ForeignKey(
            entity = MachineEntity::class,
            parentColumns = ["id"],
            childColumns = ["machineId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["fromSiteId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["toSiteId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("machineId"), Index("fromSiteId"), Index("toSiteId")]
)
data class MachineTransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val machineId: Long,
    val fromSiteId: Long?,
    val toSiteId: Long?,
    val stateAtMove: String,
    val note: String = "",
    val photoPath: String? = null,
    val movedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "consumables",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["siteId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("siteId")]
)
data class ConsumableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteId: Long,
    val name: String,
    val unit: String = "pcs",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["siteId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("siteId"), Index("workerId"), Index("date")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteId: Long,
    val workerId: Long? = null,
    val direction: String, // IN | OUT
    val category: String,
    val amountPaise: Long,
    val mode: String = PaymentMode.CASH,
    val partyName: String = "",
    val partyNumber: String = "", // Phone / UPI ID / last 4 digits
    val paidByTag: String = "Self",
    val refNote: String = "",
    val receiptPhotoPath: String? = null,
    val date: String, // YYYY-MM-DD
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "consumable_logs",
    foreignKeys = [
        ForeignKey(
            entity = ConsumableEntity::class,
            parentColumns = ["id"],
            childColumns = ["consumableId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedPaymentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("consumableId"), Index("linkedPaymentId")]
)
data class ConsumableLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val consumableId: Long,
    val direction: String, // ADDED | USED
    val qty: Double,
    val linkedPaymentId: Long? = null,
    val note: String = "",
    val loggedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "site_photos",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["siteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("siteId")]
)
data class SitePhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteId: Long,
    val photoPath: String,
    val caption: String = "",
    val takenAt: Long = System.currentTimeMillis()
)
