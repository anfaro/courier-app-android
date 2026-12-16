package com.anfaro.courier.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anfaro.courier.core.data.repository.SessionRepository
import com.anfaro.courier.core.data.repository.SettingsRepository
import com.anfaro.courier.core.data.util.cutoffPeriod
import com.anfaro.courier.core.data.util.shiftPeriod
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

data class EarningsDay(
    val date: String,
    val delivered: Int,
    val earnings: Long,
)

data class EarningsUiState(
    val periodStart: String = "",
    val periodEnd: String = "",
    val totalDelivered: Int = 0,
    val totalEarnings: Long = 0,
    val ratePerPackage: Int = 1500,
    val dailyBreakdown: List<EarningsDay> = emptyList(),
    val bestDay: EarningsDay? = null,
    val dailyAverage: Long = 0,
    val isCurrentPeriod: Boolean = true,
) {
    val maxEarnings: Long get() = dailyBreakdown.maxOfOrNull { it.earnings } ?: 0L
}

@HiltViewModel
class EarningsViewModel @Inject constructor(
    sessionRepository: SessionRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val period = MutableStateFlow(cutoffPeriod(LocalDate.now()))

    val uiState: StateFlow<EarningsUiState> = combine(
        sessionRepository.observeSessions(),
        settingsRepository.observeProfile(),
        period,
    ) { sessions, profile, (start, end) ->
        val rate = profile?.rate ?: 1500
        val startDate = start.toString()
        val endDate = end.toString()
        val inPeriod = sessions.filter { it.date in startDate..endDate }
        val byDate = inPeriod.groupBy { it.date }
            .map { (date, daySessions) ->
                val delivered = daySessions.sumOf { it.deliveredPackages.toIntOrNull() ?: 0 }
                EarningsDay(
                    date = date,
                    delivered = delivered,
                    earnings = delivered.toLong() * rate,
                )
            }
            .sortedByDescending { it.date }
        val totalDelivered = byDate.sumOf { it.delivered }
        val today = LocalDate.now().toString()
        EarningsUiState(
            periodStart = startDate,
            periodEnd = endDate,
            totalDelivered = totalDelivered,
            totalEarnings = totalDelivered.toLong() * rate,
            ratePerPackage = rate,
            dailyBreakdown = byDate,
            bestDay = byDate.maxByOrNull { it.earnings },
            dailyAverage = if (byDate.isEmpty()) {
                0
            } else {
                (totalDelivered.toLong() * rate) / byDate.size
            },
            isCurrentPeriod = today in startDate..endDate,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EarningsUiState(),
    )

    fun previousPeriod() {
        period.update { shiftPeriod(it.first, direction = -1) }
    }

    fun nextPeriod() {
        val current = period.value
        val today = LocalDate.now()
        if (today.toString() in current.first.toString()..current.second.toString()) return
        period.update { shiftPeriod(it.first, direction = 1) }
    }
}
