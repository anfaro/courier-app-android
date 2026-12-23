package com.anfaro.courier.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.ProfileDao
import com.anfaro.courier.core.database.dao.SalaryDao
import com.anfaro.courier.core.database.dao.SavedRouteDao
import com.anfaro.courier.core.database.dao.SessionDao
import com.anfaro.courier.core.database.dao.SyncStateDao
import com.anfaro.courier.core.database.dao.VisitDao
import com.anfaro.courier.core.database.entity.ClusterEntity
import com.anfaro.courier.core.database.entity.CustomerClusterEntity
import com.anfaro.courier.core.database.entity.CustomerEntity
import com.anfaro.courier.core.database.entity.CustomerVisitEntity
import com.anfaro.courier.core.database.entity.IncomingEntity
import com.anfaro.courier.core.database.entity.OutboxMutationEntity
import com.anfaro.courier.core.database.entity.ProfileEntity
import com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity
import com.anfaro.courier.core.database.entity.SalaryPayoutEntity
import com.anfaro.courier.core.database.entity.ExpenseEntity
import com.anfaro.courier.core.database.entity.SavedRouteEntity
import com.anfaro.courier.core.database.entity.SessionDeliveryEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import com.anfaro.courier.core.database.entity.SyncStateEntity

@Database(
    entities = [
        ProfileEntity::class,
        CustomerEntity::class,
        ClusterEntity::class,
        CustomerClusterEntity::class,
        CustomerVisitEntity::class,
        SessionEntity::class,
        IncomingEntity::class,
        SessionDeliveryEntity::class,
        SavedRouteEntity::class,
        OutboxMutationEntity::class,
        SyncStateEntity::class,
        SalaryPayoutEntity::class,
        SalaryAdjustmentEntity::class,
        ExpenseEntity::class,
    ],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
    exportSchema = true,
)
abstract class CourierDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun salaryDao(): SalaryDao
    abstract fun customerDao(): CustomerDao
    abstract fun clusterDao(): ClusterDao
    abstract fun visitDao(): VisitDao
    abstract fun sessionDao(): SessionDao
    abstract fun savedRouteDao(): SavedRouteDao
    abstract fun outboxDao(): OutboxDao
    abstract fun syncStateDao(): SyncStateDao

    companion object {
        const val NAME = "courier.db"
    }
}
