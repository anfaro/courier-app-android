package com.anfaro.courier.feature.home.salary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.SalaryRepository
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.data.repository.SettingsRepository
import com.anfaro.courier.core.data.salary.SalaryPeriod
import com.anfaro.courier.core.data.salary.SalaryPeriods
import com.anfaro.courier.core.database.entity.ExpenseEntity
import com.anfaro.courier.core.database.entity.SalaryAdjustmentEntity
import com.anfaro.courier.core.database.entity.SalaryPayoutEntity
import com.anfaro.courier.core.database.entity.SessionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class SalaryPeriodStatus { ONGOING, AWAITING_TRANSFER, RECEIVED, UPCOMING }

data class SalaryDayRow(
    val date: String,
    val delivered: Int,
    val earnings: Long,
)

internal data class SalaryChartPoint(
    val date: LocalDate,
    val earnings: Long,
    val delivered: Int,
)

/**
 * Chronological points for every date in [period], zero-filled where
 * no session happened, so the line graph shows the full window.
 */
internal fun buildSalaryChartPoints(
    period: SalaryPeriod,
    days: List<SalaryDayRow>,
): List<SalaryChartPoint> {
    val start = runCatching { LocalDate.parse(period.start) }.getOrNull() ?: return emptyList()
    val end = runCatching { LocalDate.parse(period.end) }.getOrNull() ?: return emptyList()
    val byDate = days.mapNotNull { row ->
        runCatching { LocalDate.parse(row.date) }.getOrNull()?.let { it to row }
    }.toMap()
    val last = minOf(end, LocalDate.now())
    val points = mutableListOf<SalaryChartPoint>()
    var date = start
    while (!date.isAfter(last)) {
        val row = byDate[date]
        points += SalaryChartPoint(date, row?.earnings ?: 0L, row?.delivered ?: 0)
        date = date.plusDays(1)
    }
    return points
}

data class SalarySessionRow(
    val sessionId: String,
    val date: String,
    val delivered: Int,
    val totalPackages: Int,
    val earnings: Long,
)

data class SalaryPeriodSummary(
    val period: SalaryPeriod,
    val deliveredPackages: Int,
    val gross: Long,
    val adjustmentsNet: Long,
    val expected: Long,
    val received: Long?,
    val variance: Long?,
    val status: SalaryPeriodStatus,
    val payout: SalaryPayoutEntity?,
)

data class SalaryUiState(
    val selectedPeriod: SalaryPeriod = SalaryPeriods.periodFor(LocalDate.now()),
    val ratePerPackage: Int = 1500,
    val deliveredPackages: Int = 0,
    val gross: Long = 0,
    val adjustmentsNet: Long = 0,
    val expected: Long = 0,
    val received: Long? = null,
    val variance: Long? = null,
    val status: SalaryPeriodStatus = SalaryPeriodStatus.ONGOING,
    val payout: SalaryPayoutEntity? = null,
    val unpaidBalance: Long = 0,
    val unpaidPeriods: Int = 0,
    val expensesTotal: Long = 0,
    val days: List<SalaryDayRow> = emptyList(),
    val sessions: List<SalarySessionRow> = emptyList(),
    val adjustments: List<SalaryAdjustmentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val history: List<SalaryPeriodSummary> = emptyList(),
    val isCurrentPeriod: Boolean = true,
) {
    val hasReceived: Boolean get() = received != null
    val maxDayEarnings: Long get() = days.maxOfOrNull { it.earnings } ?: 0L
}

private data class PeriodComputation(
    val delivered: Int,
    val gross: Long,
    val adjustmentsNet: Long,
    val expected: Long,
)

@HiltViewModel
class SalaryViewModel @Inject constructor(
    private val salaryRepository: SalaryRepository,
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(SalaryPeriods.periodFor(LocalDate.now()))

    private data class SalaryInputs(
        val sessions: List<com.anfaro.courier.core.database.entity.SessionEntity>,
        val rate: Int,
        val payouts: List<SalaryPayoutEntity>,
        val adjustments: List<SalaryAdjustmentEntity>,
        val expenses: List<ExpenseEntity>,
    )

    private val inputs = combine(
        sessionRepository.observeSessions(),
        settingsRepository.observeProfile(),
        salaryRepository.observePayouts(),
        salaryRepository.observeAdjustments(),
        salaryRepository.observeExpenses(),
    ) { sessions, profile, payouts, adjustments, expenses ->
        SalaryInputs(sessions, profile?.rate ?: 1500, payouts, adjustments, expenses)
    }

    val uiState: StateFlow<SalaryUiState> = combine(inputs, selectedPeriod) { input, period ->
        val sessions = input.sessions
        val payouts = input.payouts
        val adjustments = input.adjustments
        val expenses = input.expenses
        val profileRate = input.rate
        val rate = profileRate
        val today = LocalDate.now()

        fun compute(p: SalaryPeriod): PeriodComputation {
            val inPeriod = sessions.filter { it.date in p.start..p.end }
            val delivered = inPeriod.sumOf { it.deliveredPackages.toIntOrNull() ?: 0 }
            val gross = delivered.toLong() * rate
            val adjNet = adjustments
                .filter { it.periodStart == p.start }
                .sumOf { it.signedAmount.toLong() }
            val payout = payouts.firstOrNull { it.periodStart == p.start }
            val expected = payout?.expectedSnapshot?.toLong() ?: (gross + adjNet)
            return PeriodComputation(delivered, gross, adjNet, expected)
        }

        fun statusOf(p: SalaryPeriod, payout: SalaryPayoutEntity?): SalaryPeriodStatus {
            if (payout?.transferredAmount != null) return SalaryPeriodStatus.RECEIVED
            val todayStr = today.toString()
            return when {
                todayStr < p.start -> SalaryPeriodStatus.UPCOMING
                todayStr <= p.end -> SalaryPeriodStatus.ONGOING
                else -> SalaryPeriodStatus.AWAITING_TRANSFER
            }
        }

        val computation = compute(period)
        val payout = payouts.firstOrNull { it.periodStart == period.start }
        val received = payout?.transferredAmount?.let { salary ->
            salary.toLong() + (payout.bonusReceived ?: 0)
        }

        val periodSessions = sessions
            .filter { it.date in period.start..period.end }
            .sortedByDescending { it.date }
        val days = periodSessions
            .groupBy { it.date }
            .map { (date, daySessions) ->
                val delivered = daySessions.sumOf { it.deliveredPackages.toIntOrNull() ?: 0 }
                SalaryDayRow(date, delivered, delivered.toLong() * rate)
            }
            .sortedByDescending { it.date }
        val sessionRows = periodSessions.map { session: SessionEntity ->
            val delivered = session.deliveredPackages.toIntOrNull() ?: 0
            SalarySessionRow(
                sessionId = session.id,
                date = session.date,
                delivered = delivered,
                totalPackages = session.totalPackages.toIntOrNull() ?: 0,
                earnings = delivered.toLong() * rate,
            )
        }

        val periodExpenses = expenses.filter { it.date in period.start..period.end }
            .sortedByDescending { it.date }
        val periodAdjustments = adjustments.filter { it.periodStart == period.start }

        val recents = SalaryPeriods.recentPeriods(today, 12)
        val history = recents.map { p ->
            val c = compute(p)
            val pay = payouts.firstOrNull { it.periodStart == p.start }
            val rec = pay?.transferredAmount?.let { it.toLong() + (pay.bonusReceived ?: 0) }
            SalaryPeriodSummary(
                period = p,
                deliveredPackages = c.delivered,
                gross = c.gross,
                adjustmentsNet = c.adjustmentsNet,
                expected = c.expected,
                received = rec,
                variance = rec?.minus(c.expected),
                status = statusOf(p, pay),
                payout = pay,
            )
        }
        val visibleHistory = history.filter {
            it.expected > 0 || it.payout != null || it.adjustmentsNet != 0L
        }
        val unpaid = visibleHistory.filter {
            it.status == SalaryPeriodStatus.AWAITING_TRANSFER && it.expected > 0
        }
        val todayStr = today.toString()

        SalaryUiState(
            selectedPeriod = period,
            ratePerPackage = rate,
            deliveredPackages = computation.delivered,
            gross = computation.gross,
            adjustmentsNet = computation.adjustmentsNet,
            expected = computation.expected,
            received = received,
            variance = received?.minus(computation.expected),
            status = statusOf(period, payout),
            payout = payout,
            unpaidBalance = unpaid.sumOf { it.expected },
            unpaidPeriods = unpaid.size,
            expensesTotal = periodExpenses.sumOf { it.amount.toLong() },
            days = days,
            sessions = sessionRows,
            adjustments = periodAdjustments,
            expenses = periodExpenses,
            history = visibleHistory,
            // True only when the SELECTED period is the current one;
            // drives the next-period arrow's enabled state.
            isCurrentPeriod = period.start == SalaryPeriods.periodFor(today).start,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SalaryUiState(),
    )

    fun selectPeriod(period: SalaryPeriod) {
        selectedPeriod.value = period
    }

    fun previousPeriod() {
        selectedPeriod.update { SalaryPeriods.shift(it, -1) }
    }

    fun nextPeriod() {
        val current = SalaryPeriods.periodFor(LocalDate.now())
        if (selectedPeriod.value.start >= current.start) return
        selectedPeriod.update { SalaryPeriods.shift(it, 1) }
    }

    fun recordTransfer(
        transferredAmount: Int,
        bonusReceived: Int,
        receivedDate: String,
        method: String?,
        note: String?,
        onResult: (Result<Unit>) -> Unit,
    ) {
        val period = selectedPeriod.value
        viewModelScope.launch {
            onResult(
                salaryRepository.recordTransfer(
                    periodStart = period.start,
                    transferredAmount = transferredAmount,
                    bonusReceived = bonusReceived,
                    receivedDate = receivedDate,
                    method = method,
                    note = note,
                ),
            )
        }
    }

    fun addExpense(
        date: String,
        category: String,
        amount: Int,
        note: String?,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(salaryRepository.addExpense(date, category, amount, note))
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch { salaryRepository.deleteExpense(id) }
    }
}
