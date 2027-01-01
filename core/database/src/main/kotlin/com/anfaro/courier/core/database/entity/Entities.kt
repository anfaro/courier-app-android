package com.anfaro.courier.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local representation of the signed-in user's server profile.
 * Kept as a single row with a fixed id.
 */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val role: String,
    val rate: Int = 1500,
    val targetSystem: Boolean = true,
    val getGeocode: Boolean = true,
    val serverVersion: Int = 0,
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phoneNumber: String? = null,
    val address: String = "",
    val latitude: String? = null,
    val longitude: String? = null,
    val housePictureUrl: String? = null,
    val housePicturesJson: String? = null,
    val validHousePictureUrl: Boolean? = null,
    /** Accuracy (meters) of the stored pin, when known. */
    val locationAccuracy: Int? = null,
    /** "auto" (auto-geocode) | "manual" (editor/pick-on-map) | null (unknown/legacy). */
    val geocodeSource: String? = null,
    /** normal | placeholder | backfill_unknown | backfill_out_of_area |
     *  backfill_unclear. Non-normal rows are hidden system buckets. */
    val kind: String = "normal",
    val landmark: String? = null,
    val accessInfo: String? = null,
    val notes: String? = null,
    val shareToken: String? = null,
    val shareTokenExpiresAt: Long? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    val serverVersion: Int = 0,
)

@Entity(tableName = "clusters")
data class ClusterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val notes: String? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    val serverVersion: Int = 0,
)

@Entity(
    tableName = "customer_clusters",
    primaryKeys = ["customerId", "clusterId"],
)
data class CustomerClusterEntity(
    val customerId: String,
    val clusterId: String,
    val serverVersion: Int = 0,
)

@Entity(tableName = "customer_visits")
data class CustomerVisitEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val userId: String? = null,
    val userName: String? = null,
    val visitedAt: Long,
    val checkedOutAt: Long? = null,
    val notes: String? = null,
    val serverVersion: Int = 0,
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val date: String,
    val totalPackages: String = "0",
    val deliveredPackages: String = "0",
    val finalized: Boolean = false,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    val serverVersion: Int = 0,
)

@Entity(tableName = "incomings")
data class IncomingEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val time: Long,
    val packages: String,
    val createdAt: Long? = null,
    val serverVersion: Int = 0,
)

@Entity(tableName = "session_deliveries")
data class SessionDeliveryEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val incomingId: String,
    val customerId: String,
    val packages: String = "1",
    val status: String = "pending",
    /** Epoch millis when the delivery entered its current status; null while pending. */
    val statusAt: Long? = null,
    val createdAt: Long? = null,
    val serverVersion: Int = 0,
)

@Entity(tableName = "saved_routes")
data class SavedRouteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val customerIdsJson: String,
    val startLat: String? = null,
    val startLng: String? = null,
    val endLat: String? = null,
    val endLng: String? = null,
    val createdAt: Long? = null,
    val serverVersion: Int = 0,
)

/**
 * Durable queue of local mutations waiting to be pushed to the backend.
 * [id] is the idempotency key sent as clientMutationId.
 */
@Entity(tableName = "outbox_mutations")
data class OutboxMutationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val entityId: String,
    val payloadJson: String,
    val baseVersion: Int? = null,
    val status: String = OutboxStatus.PENDING,
    val attempts: Int = 0,
    val lastError: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

object OutboxStatus {
    const val PENDING = "PENDING"
    const val FAILED = "FAILED"
    const val CONFLICT = "CONFLICT"
}

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(
    tableName = "salary_payouts",
    indices = [
        Index(value = ["userId", "periodStart"], unique = true),
        Index(value = ["createdAt"]),
    ],
)
data class SalaryPayoutEntity(
    @PrimaryKey val id: String,
    val userId: String,
    /** Cutoff period start (yyyy-MM-dd). */
    val periodStart: String,
    val periodEnd: String,
    val expectedPayDate: String?,
    /** expected | received (computed/actual states derived in UI). */
    val status: String = "expected",
    /** Frozen expected net pay (admin-set at payout time), rupiah. */
    val expectedSnapshot: Int? = null,
    /** Actual transferred salary recorded by the courier, rupiah. */
    val transferredAmount: Int? = null,
    val bonusReceived: Int? = null,
    val receivedDate: String? = null,
    val method: String? = null,
    val note: String? = null,
    val serverVersion: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Entity(
    tableName = "salary_adjustments",
    indices = [Index(value = ["userId", "periodStart"])],
)
data class SalaryAdjustmentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val periodStart: String,
    /** bonus | allowance | deduction | advance */
    val type: String,
    val amount: Int,
    val label: String,
    val note: String? = null,
    val createdBy: String? = null,
    val serverVersion: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    /** Signed contribution to expected pay. */
    val signedAmount: Int
        get() = if (type == "deduction" || type == "advance") -amount else amount
}

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["userId", "date"])],
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    /** yyyy-MM-dd */
    val date: String,
    val category: String,
    val amount: Int,
    val note: String? = null,
    val serverVersion: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)
