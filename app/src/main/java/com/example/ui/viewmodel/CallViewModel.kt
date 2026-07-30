package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CallDatabase
import com.example.data.model.CallRecord
import com.example.data.model.CallStats
import com.example.data.model.CallTag
import com.example.data.model.CallType
import com.example.data.repository.CallRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class DateRangeFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month")
}

class CallViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CallRepository
    val permissionGranted = MutableStateFlow(false)

    val searchQuery = MutableStateFlow("")
    val selectedTypeFilter = MutableStateFlow<CallType?>(null)
    val selectedTagFilter = MutableStateFlow<CallTag?>(null)
    val selectedDateRange = MutableStateFlow(DateRangeFilter.ALL)

    val selectedCallForDetail = MutableStateFlow<CallRecord?>(null)
    val selectedCallForEditor = MutableStateFlow<CallRecord?>(null)
    val toastMessage = MutableStateFlow<String?>(null)

    init {
        val dao = CallDatabase.getDatabase(application).callRecordDao()
        repository = CallRepository(application, dao)

        viewModelScope.launch {
            repository.seedSampleDataIfEmpty()
        }
    }

    val rawCallRecords: StateFlow<List<CallRecord>> = repository.allCallRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val blockedCallers: StateFlow<List<CallRecord>> = repository.blockedCallers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val spamFlaggedRecords: StateFlow<List<CallRecord>> = repository.spamFlaggedRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val reminderRecords: StateFlow<List<CallRecord>> = repository.reminderRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredCallRecords: StateFlow<List<CallRecord>> = combine(
        rawCallRecords,
        searchQuery,
        selectedTypeFilter,
        selectedTagFilter,
        selectedDateRange
    ) { records, query, typeFilter, tagFilter, dateRange ->
        var list = records

        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter {
                it.contactName.lowercase().contains(q) ||
                it.phoneNumber.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
            }
        }

        if (typeFilter != null) {
            list = list.filter { it.callType == typeFilter }
        }

        if (tagFilter != null) {
            list = list.filter { it.tag == tagFilter }
        }

        if (dateRange != DateRangeFilter.ALL) {
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()
            val startTime = when (dateRange) {
                DateRangeFilter.TODAY -> {
                    cal.apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                DateRangeFilter.THIS_WEEK -> now - TimeUnit.DAYS.toMillis(7)
                DateRangeFilter.THIS_MONTH -> now - TimeUnit.DAYS.toMillis(30)
                DateRangeFilter.ALL -> 0L
            }
            list = list.filter { it.timestamp >= startTime }
        }

        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val callStats: StateFlow<CallStats> = rawCallRecords.combine(selectedDateRange) { records, dateRange ->
        var list = records
        if (dateRange != DateRangeFilter.ALL) {
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()
            val startTime = when (dateRange) {
                DateRangeFilter.TODAY -> {
                    cal.apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                DateRangeFilter.THIS_WEEK -> now - TimeUnit.DAYS.toMillis(7)
                DateRangeFilter.THIS_MONTH -> now - TimeUnit.DAYS.toMillis(30)
                DateRangeFilter.ALL -> 0L
            }
            list = list.filter { it.timestamp >= startTime }
        }
        repository.calculateStats(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CallStats()
    )

    fun syncSystemCallLogs() {
        viewModelScope.launch {
            val addedCount = repository.syncSystemCallLogs()
            if (addedCount > 0) {
                showToast("Synced $addedCount new call records from Android system log!")
            } else {
                showToast("Call log is up to date.")
            }
        }
    }

    fun seedSampleData() {
        viewModelScope.launch {
            repository.seedSampleDataInternal()
            showToast("Loaded sample call history entries!")
        }
    }

    fun updateCallNoteAndTag(callId: Long, note: String, tag: CallTag) {
        viewModelScope.launch {
            val record = rawCallRecords.value.find { it.id == callId }
            if (record != null) {
                val updated = record.copy(
                    note = note,
                    tag = tag,
                    isSpamFlagged = (tag == CallTag.SPAM)
                )
                repository.updateCallRecord(updated)
                showToast("Saved call notes & tag!")
            }
        }
    }

    fun setFollowUpReminder(callId: Long, reminderTimestamp: Long, reminderNote: String) {
        viewModelScope.launch {
            val record = rawCallRecords.value.find { it.id == callId }
            if (record != null) {
                val updated = record.copy(
                    hasReminder = true,
                    reminderTimestamp = reminderTimestamp,
                    reminderNote = reminderNote
                )
                repository.updateCallRecord(updated)
                showToast("Follow-up reminder set!")
            }
        }
    }

    fun clearReminder(callId: Long) {
        viewModelScope.launch {
            val record = rawCallRecords.value.find { it.id == callId }
            if (record != null) {
                val updated = record.copy(
                    hasReminder = false,
                    reminderTimestamp = null,
                    reminderNote = ""
                )
                repository.updateCallRecord(updated)
                showToast("Reminder cleared.")
            }
        }
    }

    fun toggleBlockNumber(phoneNumber: String, currentBlockedStatus: Boolean) {
        viewModelScope.launch {
            val newStatus = !currentBlockedStatus
            repository.toggleBlockNumber(phoneNumber, newStatus)
            if (newStatus) {
                showToast("Blocked $phoneNumber")
            } else {
                showToast("Unblocked $phoneNumber")
            }
        }
    }

    fun toggleSpamFlag(phoneNumber: String, currentSpamStatus: Boolean) {
        viewModelScope.launch {
            val newStatus = !currentSpamStatus
            repository.toggleSpamFlag(phoneNumber, newStatus)
            if (newStatus) {
                showToast("Flagged $phoneNumber as Spam")
            } else {
                showToast("Removed Spam flag for $phoneNumber")
            }
        }
    }

    fun addManualCallRecord(phoneNumber: String, name: String, type: CallType, durationMins: Int, note: String, tag: CallTag) {
        viewModelScope.launch {
            val newRecord = CallRecord(
                phoneNumber = phoneNumber.ifBlank { "+1 (555) 000-1234" },
                contactName = name,
                callType = type,
                timestamp = System.currentTimeMillis(),
                durationSeconds = durationMins * 60,
                note = note,
                tag = tag,
                isSpamFlagged = (tag == CallTag.SPAM)
            )
            repository.insertCallRecord(newRecord)
            showToast("Added manual call entry.")
        }
    }

    fun deleteCallRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteCallRecord(id)
            showToast("Call log deleted.")
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAll()
            showToast("Cleared all call logs.")
        }
    }

    fun showToast(msg: String) {
        toastMessage.value = msg
    }

    fun clearToast() {
        toastMessage.value = null
    }

    fun getExportJson(): String {
        return repository.exportToJson(filteredCallRecords.value)
    }

    fun getExportCsv(): String {
        return repository.exportToCsv(filteredCallRecords.value)
    }
}
