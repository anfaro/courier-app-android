package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.data.salary.SalaryPeriods
import com.anfaro.courier.core.data.sync.MutationPayloads
import com.anfaro.courier.core.data.sync.OutboxWriter
import com.anfaro.courier.core.database.dao.ProfileDao
import com.anfaro.courier.core.database.dao.SalaryDao
import com.anfaro.courier.core.database.entity.ExpenseEntity
import com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity
import com.anfaro.courier.core.database.entity.SalaryPayoutEntity
import com.anfaro.courier.core.data.util.IdGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local-first salary data: payout actuals (recorded by the courier),
 * admin adjustments, and personal expenses. All mutations go through
 * the outbox (salary_payout / salary_adjustment / expense entities).
 */
@Singleton
class SalaryRepository @Inject constructor(
    private val salaryDao: SalaryDao,
    private val profileDao: ProfileDao,
    private val outboxDao: com.anfaro.courier.core.database.dao.OutboxDao,
    private val outboxWriter: OutboxWriter,
) {
    private fun userIdFlow(): Flow<String?> = profileDao.observe().let { flow ->
        flow.map { it?.id }
    }

    fun observePayouts(): Flow<List<SalaryPayoutEntity>> =
        userIdFlow().flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else salaryDao.observePayouts(userId)
        }

    fun observeAdjustments(): Flow<List<SalaryAdjustmentEntity>> =
        userIdFlow().flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else salaryDao.observeAdjustments(userId)
        }

    fun observeExpenses(): Flow<List<ExpenseEntity>> =
        userIdFlow().flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else salaryDao.observeExpenses(userId)
        }

    private suspend fun currentUserId(): String =
        profileDao.observe().first()?.id
            ?: throw IllegalStateException("Not signed in")

    /**
     * Records the actual salary transfer received for [periodStart]
     * (creates the payout row when none exists yet, e.g. no admin entry).
     */
    suspend fun recordTransfer(
        periodStart: String,
        transferredAmount: Int,
        bonusReceived: Int,
        receivedDate: String,
        method: String?,
        note: String?,
    ): Result<Unit> = runCatching {
        val userId = currentUserId()
        val now = System.currentTimeMillis()
        val existing = salaryDao.getPayoutByPeriod(userId, periodStart)
        val updated = if (existing != null) {
            existing.copy(
                transferredAmount = transferredAmount,
                bonusReceived = bonusReceived,
                receivedDate = receivedDate,
                method = method,
                note = note,
                status = "received",
                updatedAt = now,
            )
        } else {
            val window = SalaryPeriods.windowForStart(LocalDate.parse(periodStart))
            SalaryPayoutEntity(
                id = IdGenerator.newId(),
                userId = userId,
                periodStart = periodStart,
                periodEnd = window.end,
                expectedPayDate = window.payDate,
                status = "received",
                transferredAmount = transferredAmount,
                bonusReceived = bonusReceived,
                receivedDate = receivedDate,
                method = method,
                note = note,
                createdAt = now,
                updatedAt = now,
            )
        }
        salaryDao.upsertPayout(updated)
        outboxWriter.enqueueUpsert(
            type = "salary_payout.upsert",
            entityId = updated.id,
            payload = MutationPayloads.salaryPayout(updated),
            baseVersion = existing?.serverVersion?.takeIf { it > 0 },
        )
    }

    suspend fun addExpense(
        date: String,
        category: String,
        amount: Int,
        note: String?,
    ): Result<Unit> = runCatching {
        val userId = currentUserId()
        val now = System.currentTimeMillis()
        val expense = ExpenseEntity(
            id = IdGenerator.newId(),
            userId = userId,
            date = date,
            category = category,
            amount = amount,
            note = note,
            createdAt = now,
            updatedAt = now,
        )
        salaryDao.upsertExpense(expense)
        outboxWriter.enqueueUpsert(
            type = "expense.upsert",
            entityId = expense.id,
            payload = MutationPayloads.expense(expense),
            baseVersion = null,
        )
    }

    suspend fun deleteExpense(id: String): Result<Unit> = runCatching {
        val existing = salaryDao.observeExpenses(currentUserId()).first()
            .firstOrNull { it.id == id }
        salaryDao.deleteExpense(id)
        outboxDao.deletePendingForEntity(id)
        outboxWriter.enqueue(
            type = "expense.delete",
            entityId = id,
            payload = MutationPayloads.deleteById(id),
            baseVersion = existing?.serverVersion?.takeIf { it > 0 },
        )
    }

    /** Admin adjustment entry (server accepts only from superadmins). */
    suspend fun upsertAdjustment(
        userId: String,
        periodStart: String,
        type: String,
        amount: Int,
        label: String,
        note: String?,
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val adjustment = SalaryAdjustmentEntity(
            id = IdGenerator.newId(),
            userId = userId,
            periodStart = periodStart,
            type = type,
            amount = amount,
            label = label,
            note = note,
            createdAt = now,
            updatedAt = now,
        )
        salaryDao.upsertAdjustment(adjustment)
        outboxWriter.enqueueUpsert(
            type = "salary_adjustment.upsert",
            entityId = adjustment.id,
            payload = MutationPayloads.salaryAdjustment(adjustment),
            baseVersion = null,
        )
    }
}
