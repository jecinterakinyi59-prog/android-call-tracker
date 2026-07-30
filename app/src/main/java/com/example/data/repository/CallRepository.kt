package com.example.data.repository

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.example.data.local.CallRecordDao
import com.example.data.local.CallRecordEntity
import com.example.data.model.CallRecord
import com.example.data.model.CallStats
import com.example.data.model.CallTag
import com.example.data.model.CallType
import com.example.data.model.TopContactStat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

class CallRepository(
    private val context: Context,
    private val dao: CallRecordDao
) {
    val allCallRecords: Flow<List<CallRecord>> = dao.getAllCallRecords().map { list ->
        list.map { it.toDomainModel() }
    }

    val blockedCallers: Flow<List<CallRecord>> = dao.getBlockedCallers().map { list ->
        list.map { it.toDomainModel() }
    }

    val spamFlaggedRecords: Flow<List<CallRecord>> = dao.getSpamFlaggedRecords().map { list ->
        list.map { it.toDomainModel() }
    }

    val reminderRecords: Flow<List<CallRecord>> = dao.getRecordsWithReminders().map { list ->
        list.map { it.toDomainModel() }
    }

    suspend fun syncSystemCallLogs(): Int = withContext(Dispatchers.IO) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return@withContext 0

        val existingRecordsMap = dao.getAllCallRecords().first()
            .associateBy { "${it.phoneNumber}_${it.timestamp}" }

        val systemRecords = mutableListOf<CallRecordEntity>()
        val contentResolver: ContentResolver = context.contentResolver

        try {
            val cursor = contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.TYPE,
                    CallLog.Calls.DATE,
                    CallLog.Calls.DURATION
                ),
                null,
                null,
                "${CallLog.Calls.DATE} DESC LIMIT 200"
            )

            cursor?.use { c ->
                val numberIdx = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val typeIdx = c.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = c.getColumnIndex(CallLog.Calls.DATE)
                val durationIdx = c.getColumnIndex(CallLog.Calls.DURATION)

                while (c.moveToNext()) {
                    val rawNumber = c.getString(numberIdx) ?: "Unknown"
                    val name = c.getString(nameIdx) ?: ""
                    val typeInt = c.getInt(typeIdx)
                    val date = c.getLong(dateIdx)
                    val duration = c.getInt(durationIdx)

                    val callType = when (typeInt) {
                        CallLog.Calls.INCOMING_TYPE -> CallType.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallType.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallType.MISSED
                        CallLog.Calls.REJECTED_TYPE -> CallType.REJECTED
                        CallLog.Calls.BLOCKED_TYPE -> CallType.BLOCKED
                        else -> CallType.INCOMING
                    }

                    val key = "${rawNumber}_${date}"
                    val existing = existingRecordsMap[key]

                    if (existing == null) {
                        systemRecords.add(
                            CallRecordEntity(
                                phoneNumber = rawNumber,
                                contactName = name,
                                callType = callType.name,
                                timestamp = date,
                                durationSeconds = duration,
                                tag = if (rawNumber.startsWith("+1800") || rawNumber.startsWith("+1888")) "SPAM" else "NONE",
                                isSpamFlagged = rawNumber.startsWith("+1800") || rawNumber.startsWith("+1888")
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (systemRecords.isNotEmpty()) {
            dao.insertCallRecords(systemRecords)
        }
        return@withContext systemRecords.size
    }

    suspend fun seedSampleDataIfEmpty() = withContext(Dispatchers.IO) {
        val currentCount = dao.getAllCallRecords().first().size
        if (currentCount == 0) {
            seedSampleDataInternal()
        }
    }

    suspend fun seedSampleDataInternal() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val hourMs = TimeUnit.HOURS.toMillis(1)

        val samples = listOf(
            CallRecordEntity(
                phoneNumber = "+1 (555) 019-2831",
                contactName = "Sarah Jenkins",
                callType = CallType.INCOMING.name,
                timestamp = now - 25 * 60 * 1000, // 25 mins ago
                durationSeconds = 482,
                note = "Reviewed Q3 marketing roadmap and campaign budget.",
                tag = CallTag.WORK.name
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 014-9922",
                contactName = "David Miller",
                callType = CallType.OUTGOING.name,
                timestamp = now - 2 * hourMs,
                durationSeconds = 125,
                note = "Quick check-in regarding tomorrow's client presentation.",
                tag = CallTag.CLIENT.name
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 018-4411",
                contactName = "Mom",
                callType = CallType.INCOMING.name,
                timestamp = now - 5 * hourMs,
                durationSeconds = 1840,
                note = "Caught up on weekend dinner plans with family.",
                tag = CallTag.FAMILY.name
            ),
            CallRecordEntity(
                phoneNumber = "+1 (800) 555-0199",
                contactName = "Potential Robocall",
                callType = CallType.MISSED.name,
                timestamp = now - 8 * hourMs,
                durationSeconds = 0,
                note = "Suspected telemarketing auto-dialer.",
                tag = CallTag.SPAM.name,
                isSpamFlagged = true
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 012-7788",
                contactName = "Alex Rivera (VIP)",
                callType = CallType.INCOMING.name,
                timestamp = now - 1 * dayMs + 3 * hourMs,
                durationSeconds = 940,
                note = "Confirmed contract renewal terms. Send PDF quote.",
                tag = CallTag.VIP.name,
                hasReminder = true,
                reminderTimestamp = now + 4 * hourMs,
                reminderNote = "Send contract PDF to Alex"
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 017-3320",
                contactName = "Tech Support",
                callType = CallType.OUTGOING.name,
                timestamp = now - 1 * dayMs + 7 * hourMs,
                durationSeconds = 310,
                note = "Resolved router connectivity issue.",
                tag = CallTag.PERSONAL.name
            ),
            CallRecordEntity(
                phoneNumber = "+1 (888) 999-0012",
                contactName = "Blocked Telemarketer",
                callType = CallType.BLOCKED.name,
                timestamp = now - 2 * dayMs,
                durationSeconds = 0,
                note = "Auto-blocked suspected spam ring.",
                tag = CallTag.SPAM.name,
                isBlocked = true,
                isSpamFlagged = true
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 019-2831",
                contactName = "Sarah Jenkins",
                callType = CallType.OUTGOING.name,
                timestamp = now - 2 * dayMs + 4 * hourMs,
                durationSeconds = 612,
                note = "Initial brainstorm for brand redesign.",
                tag = CallTag.WORK.name
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 011-4567",
                contactName = "Dr. Evans Clinic",
                callType = CallType.MISSED.name,
                timestamp = now - 3 * dayMs,
                durationSeconds = 0,
                note = "Annual checkup appointment confirmation missed.",
                tag = CallTag.PERSONAL.name,
                hasReminder = true,
                reminderTimestamp = now + 1 * dayMs,
                reminderNote = "Call back Dr. Evans clinic"
            ),
            CallRecordEntity(
                phoneNumber = "+1 (555) 018-4411",
                contactName = "Mom",
                callType = CallType.OUTGOING.name,
                timestamp = now - 4 * dayMs,
                durationSeconds = 720,
                tag = CallTag.FAMILY.name
            )
        )

        dao.insertCallRecords(samples)
    }

    suspend fun insertCallRecord(record: CallRecord): Long = withContext(Dispatchers.IO) {
        dao.insertCallRecord(CallRecordEntity.fromDomainModel(record))
    }

    suspend fun updateCallRecord(record: CallRecord) = withContext(Dispatchers.IO) {
        dao.updateCallRecord(CallRecordEntity.fromDomainModel(record))
    }

    suspend fun deleteCallRecord(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCallRecordById(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAllCallRecords()
    }

    suspend fun toggleBlockNumber(phoneNumber: String, isBlocked: Boolean) = withContext(Dispatchers.IO) {
        dao.setBlockedStatusForNumber(phoneNumber, isBlocked)
    }

    suspend fun toggleSpamFlag(phoneNumber: String, isSpam: Boolean) = withContext(Dispatchers.IO) {
        dao.setSpamStatusForNumber(phoneNumber, isSpam)
    }

    fun calculateStats(records: List<CallRecord>): CallStats {
        if (records.isEmpty()) return CallStats()

        val totalCalls = records.size
        val totalDuration = records.sumOf { it.durationSeconds.toLong() }
        val incoming = records.count { it.callType == CallType.INCOMING }
        val outgoing = records.count { it.callType == CallType.OUTGOING }
        val missed = records.count { it.callType == CallType.MISSED }
        val blocked = records.count { it.isBlocked || it.callType == CallType.BLOCKED }

        val contactGroup = records.groupBy { if (it.contactName.isNotBlank()) it.contactName else it.phoneNumber }
        val topContacts = contactGroup.map { (name, list) ->
            TopContactStat(
                nameOrNumber = name,
                phoneNumber = list.first().phoneNumber,
                callCount = list.size,
                totalDurationSeconds = list.sumOf { it.durationSeconds.toLong() }
            )
        }.sortedByDescending { it.totalDurationSeconds }.take(5)

        // Find busiest call hour (0..23)
        val hourCounts = IntArray(24)
        val cal = Calendar.getInstance()
        records.forEach { r ->
            cal.timeInMillis = r.timestamp
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            if (hour in 0..23) hourCounts[hour]++
        }
        var maxHour = 14
        var maxCount = -1
        for (h in 0..23) {
            if (hourCounts[h] > maxCount) {
                maxCount = hourCounts[h]
                maxHour = h
            }
        }

        val missedPct = if (totalCalls > 0) (missed.toFloat() / totalCalls) * 100f else 0f

        return CallStats(
            totalCalls = totalCalls,
            totalDurationSeconds = totalDuration,
            incomingCount = incoming,
            outgoingCount = outgoing,
            missedCount = missed,
            blockedCount = blocked,
            topContacts = topContacts,
            busiestHour = maxHour,
            missedPercentage = missedPct
        )
    }

    fun exportToJson(records: List<CallRecord>): String {
        val jsonArray = JSONArray()
        records.forEach { r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("phoneNumber", r.phoneNumber)
                put("contactName", r.contactName)
                put("callType", r.callType.name)
                put("timestamp", r.timestamp)
                put("durationSeconds", r.durationSeconds)
                put("note", r.note)
                put("tag", r.tag.name)
                put("isBlocked", r.isBlocked)
                put("isSpamFlagged", r.isSpamFlagged)
            }
            jsonArray.put(obj)
        }
        return jsonArray.toString(2)
    }

    fun exportToCsv(records: List<CallRecord>): String {
        val sb = java.lang.StringBuilder()
        sb.append("ID,Contact Name,Phone Number,Type,Timestamp,Duration (Sec),Tag,Blocked,Spam,Note\n")
        records.forEach { r ->
            sb.append("${r.id},\"${r.contactName}\",\"${r.phoneNumber}\",${r.callType.name},${r.timestamp},${r.durationSeconds},${r.tag.name},${r.isBlocked},${r.isSpamFlagged},\"${r.note.replace("\"", "\"\"")}\"\n")
        }
        return sb.toString()
    }
}
