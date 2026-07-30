package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CallRecord
import com.example.data.model.CallTag
import com.example.data.model.CallType

@Entity(tableName = "call_records")
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val phoneNumber: String,
    val contactName: String = "",
    val callType: String, // INCOMING, OUTGOING, MISSED, REJECTED, BLOCKED
    val timestamp: Long,
    val durationSeconds: Int,
    val note: String = "",
    val tag: String = "NONE", // NONE, WORK, PERSONAL, VIP, FAMILY, CLIENT, SPAM
    val isBlocked: Boolean = false,
    val isSpamFlagged: Boolean = false,
    val hasReminder: Boolean = false,
    val reminderTimestamp: Long? = null,
    val reminderNote: String = ""
) {
    fun toDomainModel(): CallRecord {
        return CallRecord(
            id = id,
            phoneNumber = phoneNumber,
            contactName = contactName,
            callType = try { CallType.valueOf(callType) } catch (e: Exception) { CallType.INCOMING },
            timestamp = timestamp,
            durationSeconds = durationSeconds,
            note = note,
            tag = try { CallTag.valueOf(tag) } catch (e: Exception) { CallTag.NONE },
            isBlocked = isBlocked,
            isSpamFlagged = isSpamFlagged,
            hasReminder = hasReminder,
            reminderTimestamp = reminderTimestamp,
            reminderNote = reminderNote
        )
    }

    companion object {
        fun fromDomainModel(record: CallRecord): CallRecordEntity {
            return CallRecordEntity(
                id = record.id,
                phoneNumber = record.phoneNumber,
                contactName = record.contactName,
                callType = record.callType.name,
                timestamp = record.timestamp,
                durationSeconds = record.durationSeconds,
                note = record.note,
                tag = record.tag.name,
                isBlocked = record.isBlocked,
                isSpamFlagged = record.isSpamFlagged,
                hasReminder = record.hasReminder,
                reminderTimestamp = record.reminderTimestamp,
                reminderNote = record.reminderNote
            )
        }
    }
}
