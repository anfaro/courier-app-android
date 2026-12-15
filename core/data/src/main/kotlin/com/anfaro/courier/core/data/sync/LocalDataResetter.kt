package com.anfaro.courier.core.data.sync

import com.anfaro.courier.core.database.dao.ClusterDao
import com.anfaro.courier.core.database.dao.CustomerDao
import com.anfaro.courier.core.database.dao.OutboxDao
import com.anfaro.courier.core.database.dao.ProfileDao
import com.anfaro.courier.core.database.dao.SavedRouteDao
import com.anfaro.courier.core.database.dao.SessionDao
import com.anfaro.courier.core.database.dao.SyncStateDao
import com.anfaro.courier.core.database.dao.VisitDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDataResetter @Inject constructor(
    private val profileDao: ProfileDao,
    private val customerDao: CustomerDao,
    private val clusterDao: ClusterDao,
    private val visitDao: VisitDao,
    private val sessionDao: SessionDao,
    private val savedRouteDao: SavedRouteDao,
    private val outboxDao: OutboxDao,
    private val syncStateDao: SyncStateDao,
) {
    suspend fun clearAll() = withContext(Dispatchers.IO) {
        sessionDao.clearDeliveries()
        sessionDao.clearIncomings()
        sessionDao.clear()
        savedRouteDao.clear()
        visitDao.clear()
        clusterDao.clearLinks()
        clusterDao.clear()
        customerDao.clear()
        profileDao.clear()
        outboxDao.clear()
        syncStateDao.clear()
    }
}
