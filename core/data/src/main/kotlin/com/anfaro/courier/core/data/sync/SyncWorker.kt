package com.anfaro.courier.core.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.anfaro.courier.core.data.auth.SessionStore
import com.anfaro.courier.core.network.ApiException
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SyncWorkerEntryPoint {
    fun syncEngine(): SyncEngine
    fun sessionStore(): SessionStore
}

class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            SyncWorkerEntryPoint::class.java,
        )
        if (entryPoint.sessionStore().session.value == null) {
            return Result.success()
        }
        return try {
            entryPoint.syncEngine().sync()
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (e.statusCode >= 500 || e.statusCode == 429) {
                Result.retry()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            if (entryPoint.sessionStore().session.value == null) {
                Result.success()
            } else {
                Result.retry()
            }
        }
    }
}
