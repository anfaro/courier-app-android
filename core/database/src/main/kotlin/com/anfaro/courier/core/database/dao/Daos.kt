package com.anfaro.courier.core.database.dao

import androidx.room.Dao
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

    @Query("SELECT COUNT(*) FROM customers")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerEntity?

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

    @Query("SELECT COUNT(*) FROM clusters")
    fun observeCount(): Flow<Int>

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

    @Query("DELETE FROM customer_clusters WHERE customerId = :customerId")
    suspend fun deleteLinksForCustomer(customerId: String)

    @Query("SELECT clusterId FROM customer_clusters WHERE customerId = :customerId")
    suspend fun clusterIdsForCustomer(customerId: String): List<String>
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM customer_visits ORDER BY visitedAt DESC")
    fun observeAll(): Flow<List<CustomerVisitEntity>>

    @Query("SELECT COUNT(*) FROM customer_visits")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsert(visit: CustomerVisitEntity)

    @Query("DELETE FROM customer_visits WHERE customerId = :customerId")
    suspend fun deleteForCustomer(customerId: String)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SessionEntity?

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
    suspend fun upsertDeliveries(deliveries: List<SessionDeliveryEntity>)

    @Query("SELECT * FROM incomings WHERE sessionId = :sessionId ORDER BY createdAt DESC")
    suspend fun incomingsForSession(sessionId: String): List<IncomingEntity>
}

@Dao
interface SavedRouteDao {
    @Query("SELECT * FROM saved_routes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedRouteEntity>>

    @Upsert
    suspend fun upsert(route: SavedRouteEntity)

    @Query("DELETE FROM saved_routes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OutboxDao {
    @Query("SELECT * FROM outbox_mutations WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun pending(): List<OutboxMutationEntity>

    @Query("SELECT COUNT(*) FROM outbox_mutations WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Upsert
    suspend fun upsert(mutation: OutboxMutationEntity)

    @Query("DELETE FROM outbox_mutations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM outbox_mutations")
    suspend fun clear()
}

@Dao
interface SyncStateDao {
    @Query("SELECT value FROM sync_state WHERE `key` = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun put(state: SyncStateEntity)

    @Query("DELETE FROM sync_state")
    suspend fun clear()
}
