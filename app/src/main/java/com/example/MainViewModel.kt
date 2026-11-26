package com.example

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SmsLogEntity
import com.example.data.repository.SmsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

@Immutable
data class MainUiState(
    val recentLogs: List<SmsLogEntity> = emptyList(),
    val forwardedToday: Int = 0,
    val totalForwarded: Int = 0
)

class MainViewModel(
    private val smsRepository: SmsRepository
) : ViewModel() {
    private val todayStart: Long
        get() {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

    val uiState: StateFlow<MainUiState> = combine(
        smsRepository.getRecentLogs(),
        smsRepository.getForwardedCountToday(todayStart),
        smsRepository.getTotalForwardedCount()
    ) { logs, todayCount, totalCount ->
        MainUiState(
            recentLogs = logs,
            forwardedToday = todayCount,
            totalForwarded = totalCount
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, MainUiState())

    fun clearLogs() {
        viewModelScope.launch {
            smsRepository.clearLogs()
        }
    }

    class Factory(
        private val smsRepo: SmsRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MainViewModel(smsRepo) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
