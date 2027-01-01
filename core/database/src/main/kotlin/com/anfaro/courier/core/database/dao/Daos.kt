package com.anfaro.courier.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Upsert
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.ProfileEntity
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import com.anfaro.courier.core.database.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

data class ClusterWithCount(
    @Embedded val cluster: ClusterEntity,
    val customerCount: Int,
)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile LIMIT 1")
    fun observe(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile LIMIT 1")
    suspend fun get(): ProfileEntity?

    @Upsert
    suspend fun upsert(profile: ProfileEntity)

    @Query("DELETE FROM profile")
    suspend fun clear()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC, name ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAllOrdered(): Flow<List<CustomerEntity>>

    @Query(
        """
        SELECT * FROM customers
        WHERE name LIKE :pattern
           OR COALESCE(phoneNumber, '') LIKE :pattern
           OR address LIKE :pattern
           OR COALESCE(landmark, '') LIKE :pattern
           OR COALESCE(notes, '') LIKE :pattern
           OR COALESCE(accessInfo, '') LIKE :pattern
        ORDER BY name COLLATE NOCASE ASC
        """,
    )
    fun observeSearch(pattern: String): Flow<List<CustomerEntity>>

    @Query(
        """
        SELECT c.* FROM customers c
        INNER JOIN customer_clusters cc ON c.id = cc.customerId
        WHERE cc.clusterId = :clusterId
        ORDER BY c.name COLLATE NOCASE ASC
        """,
    )
    fun observeByCluster(clusterId: String): Flow<List<CustomerEntity>>

    @Query(
        """
        SELECT c.* FROM customers c
        INNER JOIN customer_clusters cc ON c.id = cc.customerId
        WHERE cc.clusterId = :clusterId
          AND (
            c.name LIKE :pattern
            OR COALESCE(c.phoneNumber, '') LIKE :pattern
            OR c.address LIKE :pattern
            OR COALESCE(c.landmark, '') LIKE :pattern
            OR COALESCE(c.notes, '') LIKE :pattern
            OR COALESCE(c.accessInfo, '') LIKE :pattern
          )
        ORDER BY c.name COLLATE NOCASE ASC
        """,
    )
    fun observeByClusterSearch(clusterId: String, pattern: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customer_clusters")
    fun observeAllLinks(): Flow<List<CustomerClusterEntity>>

    @Query("SELECT COUNT(*) FROM customers")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE kind = :kind ORDER BY createdAt ASC LIMIT 1")
    suspend fun getFirstByKind(kind: String): CustomerEntity?

    @Query("SELECT * FROM customers")
    suspend fun getAll(): List<CustomerEntity>

    @Upsert
    suspend fun upsert(customer: CustomerEntity)

    @Upsert
    suspend fun upsertAll(customers: List<CustomerEntity>)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM customers")
    suspend fun clear()
}

@Dao
interface ClusterDao {
    @Query("SELECT * FROM clusters ORDER BY name ASC")
    fun observeAll(): Flow<List<ClusterEntity>>

    @Query(
        """
        SELECT clusters.*,
          (SELECT COUNT(*) FROM customer_clusters
           WHERE customer_clusters.clusterId = clusters.id) AS customerCount
        FROM clusters
        ORDER BY clusters.name COLLATE NOCASE ASC
        """,
    )
    fun observeAllWithCount(): Flow<List<ClusterWithCount>>

    @Query("SELECT COUNT(*) FROM clusters")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM clusters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ClusterEntity?

    @Query("SELECT * FROM customer_clusters WHERE customerId = :customerId AND clusterId = :clusterId LIMIT 1")
    suspend fun getLink(customerId: String, clusterId: String): CustomerClusterEntity?

    @Query("SELECT * FROM clusters")
    suspend fun getAll(): List<ClusterEntity>

    @Upsert
    suspend fun upsert(cluster: ClusterEntity)

    @Upsert
    suspend fun upsertAll(clusters: List<ClusterEntity>)

    @Query("DELETE FROM clusters WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clusters")
    suspend fun clear()

    @Upsert
    suspend fun upsertLinks(links: List<CustomerClusterEntity>)

    @Query("SELECT * FROM customer_clusters")
    suspend fun getAllLinks(): List<CustomerClusterEntity>

    @Query("SELECT * FROM customer_clusters WHERE customerId = :customerId")
    suspend fun linksForCustomer(customerId: String): List<CustomerClusterEntity>

    @Query("DELETE FROM customer_clusters WHERE customerId = :customerId")
    suspend fun deleteLinksForCustomer(customerId: String)

    @Query("DELETE FROM customer_clusters WHERE clusterId = :clusterId")
    suspend fun deleteLinksForCluster(clusterId: String)

    @Query("DELETE FROM customer_clusters WHERE customerId = :customerId AND clusterId = :clusterId")
    suspend fun deleteLink(customerId: String, clusterId: String)

    @Query("DELETE FROM customer_clusters")
    suspend fun clearLinks()

    @Query("SELECT clusterId FROM customer_clusters WHERE customerId = :customerId")
    suspend fun clusterIdsForCustomer(customerId: String): List<String>
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM customer_visits ORDER BY visitedAt DESC")
    fun observeAll(): Flow<List<CustomerVisitEntity>>

    @Query("SELECT * FROM customer_visits WHERE customerId = :customerId ORDER BY visitedAt DESC LIMIT 50")
    fun observeForCustomer(customerId: String): Flow<List<CustomerVisitEntity>>

    @Query("SELECT * FROM customer_visits WHERE customerId = :customerId")
    suspend fun getForCustomer(customerId: String): List<CustomerVisitEntity>

    @Query(
        """
        SELECT * FROM customer_visits
        WHERE customerId = :customerId AND checkedOutAt IS NULL
        ORDER BY visitedAt DESC
        LIMIT 1
        """,
    )
    fun observeActiveForCustomer(customerId: String): Flow<CustomerVisitEntity?>

    @Query(
        """
        SELECT * FROM customer_visits
        WHERE customerId = :customerId AND checkedOutAt IS NULL
        ORDER BY visitedAt DESC
        LIMIT 1
        """,
    )
    suspend fun activeForCustomer(customerId: String): CustomerVisitEntity?

    @Query("SELECT COUNT(*) FROM customer_visits")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM customer_visits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerVisitEntity?

    @Upsert
    suspend fun upsert(visit: CustomerVisitEntity)

    @Upsert
    suspend fun upsertAll(visits: List<CustomerVisitEntity>)

    @Query("DELETE FROM customer_visits WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM customer_visits WHERE customerId = :customerId")
    suspend fun deleteForCustomer(customerId: String)

    @Query("DELETE FROM customer_visits")
    suspend fun clear()
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SessionEntity?>

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SessionEntity?

    @Query("SELECT * FROM sessions WHERE date = :date ORDER BY createdAt ASC LIMIT 1")
    suspend fun getByDate(date: String): SessionEntity?

    @Upsert
    suspend fun upsert(session: SessionEntity)

    @Upsert
    suspend fun upsertAll(sessions: List<SessionEntity>)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sessions")
    suspend fun clear()

    @Upsert
    suspend fun upsertIncomings(incomings: List<IncomingEntity>)

    @Upsert
    suspend fun upsertIncoming(incoming: IncomingEntity)

    @Upsert
    suspend fun upsertDeliveries(deliveries: List<SessionDeliveryEntity>)

    @Upsert
    suspend fun upsertDelivery(delivery: SessionDeliveryEntity)

    @Query("SELECT * FROM incomings WHERE id = :id LIMIT 1")
    suspend fun getIncomingById(id: String): IncomingEntity?

    @Query("SELECT * FROM session_deliveries WHERE id = :id LIMIT 1")
    suspend fun getDeliveryById(id: String): SessionDeliveryEntity?

    @Query("SELECT * FROM incomings WHERE sessionId = :sessionId ORDER BY createdAt DESC")
    suspend fun incomingsForSession(sessionId: String): List<IncomingEntity>

    @Query("SELECT * FROM incomings WHERE sessionId = :sessionId ORDER BY time ASC, createdAt ASC")
    fun observeIncomingsForSession(sessionId: String): Flow<List<IncomingEntity>>

    @Query("SELECT * FROM incomings ORDER BY time ASC, createdAt ASC")
    fun observeAllIncomings(): Flow<List<IncomingEntity>>

    @Query("SELECT * FROM session_deliveries ORDER BY createdAt ASC")
    fun observeAllDeliveries(): Flow<List<SessionDeliveryEntity>>

    @Query("SELECT * FROM session_deliveries WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    fun observeDeliveriesForSession(sessionId: String): Flow<List<SessionDeliveryEntity>>

    @Query("SELECT * FROM session_deliveries WHERE incomingId = :incomingId ORDER BY createdAt ASC")
    fun observeDeliveriesForIncoming(incomingId: String): Flow<List<SessionDeliveryEntity>>

    @Query("SELECT * FROM session_deliveries WHERE sessionId = :sessionId")
    suspend fun deliveriesForSession(sessionId: String): List<SessionDeliveryEntity>

    @Query("SELECT * FROM session_deliveries WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeDeliveriesForCustomer(customerId: String): Flow<List<SessionDeliveryEntity>>

    @Query("SELECT * FROM session_deliveries WHERE incomingId = :incomingId")
    suspend fun deliveriesForIncoming(incomingId: String): List<SessionDeliveryEntity>

    @Query("DELETE FROM incomings WHERE id = :id")
    suspend fun deleteIncomingById(id: String)

    @Query("DELETE FROM session_deliveries WHERE id = :id")
    suspend fun deleteDeliveryById(id: String)

    @Query("DELETE FROM session_deliveries WHERE incomingId = :incomingId")
    suspend fun deleteDeliveriesForIncoming(incomingId: String)

    @Query("DELETE FROM session_deliveries WHERE sessionId = :sessionId")
    suspend fun deleteDeliveriesForSession(sessionId: String)

    @Query("DELETE FROM incomings WHERE sessionId = :sessionId")
    suspend fun deleteIncomingsForSession(sessionId: String)

    @Query("DELETE FROM incomings")
    suspend fun clearIncomings()

    @Query("DELETE FROM session_deliveries")
    suspend fun clearDeliveries()
}

@Dao
interface SavedRouteDao {
    @Query("SELECT * FROM saved_routes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedRouteEntity>>

    @Query("SELECT * FROM saved_routes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedRouteEntity?

    @Upsert
    suspend fun upsert(route: SavedRouteEntity)

    @Upsert
    suspend fun upsertAll(routes: List<SavedRouteEntity>)

    @Query("DELETE FROM saved_routes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM saved_routes")
    suspend fun clear()
}

/** Row for the pending-by-type aggregate query (Settings sync card). */
data class PendingTypeCount(
    val type: String,
    val count: Int,
)

@Dao
interface OutboxDao {
    @Query("SELECT * FROM outbox_mutations WHERE status = 'PENDING' ORDER BY createdAt ASC, rowid ASC")
    suspend fun pending(): List<OutboxMutationEntity>

    @Query("SELECT * FROM outbox_mutations WHERE status = 'PENDING' ORDER BY createdAt ASC, rowid ASC")
    fun observePending(): Flow<List<OutboxMutationEntity>>

    @Query("SELECT COUNT(*) FROM outbox_mutations WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT type AS type, COUNT(*) AS count FROM outbox_mutations WHERE status = 'PENDING' GROUP BY type")
    fun observePendingCountsByType(): Flow<List<PendingTypeCount>>

    @Query("SELECT * FROM outbox_mutations WHERE status != 'PENDING' ORDER BY updatedAt DESC")
    fun observeIssues(): Flow<List<OutboxMutationEntity>>

    @Query("SELECT COUNT(*) FROM outbox_mutations WHERE status != 'PENDING'")
    fun observeIssueCount(): Flow<Int>

    @Query(
        """
        SELECT * FROM outbox_mutations
        WHERE entityId = :entityId AND status = 'PENDING'
        ORDER BY createdAt ASC, rowid ASC
        LIMIT 1
        """,
    )
    suspend fun getPendingForEntity(entityId: String): OutboxMutationEntity?

    @Query(
        """
        SELECT * FROM outbox_mutations
        WHERE entityId = :entityId
        ORDER BY createdAt ASC, rowid ASC
        LIMIT 1
        """,
    )
    suspend fun getAnyForEntity(entityId: String): OutboxMutationEntity?

    @Upsert
    suspend fun upsert(mutation: OutboxMutationEntity)

    @Query(
        """
        UPDATE outbox_mutations
        SET type = :type,
            payloadJson = :payloadJson,
            baseVersion = :baseVersion,
            updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updatePending(
        id: String,
        type: String,
        payloadJson: String,
        baseVersion: Int?,
        updatedAt: Long,
    )

    @Query("DELETE FROM outbox_mutations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM outbox_mutations WHERE entityId = :entityId AND status = 'PENDING'")
    suspend fun deletePendingForEntity(entityId: String)

    @Query("DELETE FROM outbox_mutations WHERE entityId IN (:entityIds) AND status = 'PENDING'")
    suspend fun deletePendingForEntities(entityIds: List<String>)

    /** Deletes queued mutations for [entityIds] in ANY status (session-delete cascade). */
    @Query("DELETE FROM outbox_mutations WHERE entityId IN (:entityIds)")
    suspend fun deleteAllForEntities(entityIds: List<String>)

    @Query("DELETE FROM outbox_mutations")
    suspend fun clear()
}

@Dao
interface SyncStateDao {
    @Query("SELECT value FROM sync_state WHERE `key` = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM sync_state WHERE `key` = :key LIMIT 1")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun put(state: SyncStateEntity)

    @Query("DELETE FROM sync_state")
    suspend fun clear()
}

@Dao
interface SalaryDao {
    @Query("SELECT * FROM salary_payouts WHERE userId = :userId ORDER BY periodStart DESC")
    fun observePayouts(userId: String): Flow<List<com.anfaro.courier.core.database.entity.SalaryPayoutEntity>>

    @Query("SELECT * FROM salary_payouts WHERE userId = :userId AND periodStart = :periodStart LIMIT 1")
    suspend fun getPayoutByPeriod(userId: String, periodStart: String): com.anfaro.courier.core.database.entity.SalaryPayoutEntity?

    @Query("SELECT * FROM salary_payouts WHERE id = :id LIMIT 1")
    suspend fun getPayoutById(id: String): com.anfaro.courier.core.database.entity.SalaryPayoutEntity?

    @Upsert
    suspend fun upsertPayout(payout: com.anfaro.courier.core.database.entity.SalaryPayoutEntity)

    @Query("DELETE FROM salary_payouts WHERE id = :id")
    suspend fun deletePayout(id: String)

    @Query("SELECT * FROM salary_adjustments WHERE userId = :userId ORDER BY periodStart DESC, createdAt DESC")
    fun observeAdjustments(userId: String): Flow<List<com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity>>

    @Upsert
    suspend fun upsertAdjustment(adjustment: com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity)

    @Query("DELETE FROM salary_adjustments WHERE id = :id")
    suspend fun deleteAdjustment(id: String)

    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY date DESC, createdAt DESC")
    fun observeExpenses(userId: String): Flow<List<com.anfaro.courier.core.database.entity.ExpenseEntity>>

    @Upsert
    suspend fun upsertExpense(expense: com.anfaro.courier.core.database.entity.ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: String)

    @Query("DELETE FROM salary_payouts")
    suspend fun clearPayouts()

    @Query("DELETE FROM salary_adjustments")
    suspend fun clearAdjustments()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()
}
