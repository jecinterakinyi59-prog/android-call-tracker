package com.example.data.model

enum class CallType {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED
}

enum class CallTag(val label: String) {
    NONE("General"),
    WORK("Work"),
    PERSONAL("Personal"),
    VIP("VIP"),
    FAMILY("Family"),
    CLIENT("Client"),
    SPAM("Spam / Suspicious"),
    UNKNOWN("Unknown")
}

data class CallRecord(
    val id: Long = 0,
    val phoneNumber: String,
    val contactName: String = "",
    val callType: CallType,
    val timestamp: Long,
    val durationSeconds: Int,
    val note: String = "",
    val tag: CallTag = CallTag.NONE,
    val isBlocked: Boolean = false,
    val isSpamFlagged: Boolean = false,
    val hasReminder: Boolean = false,
    val reminderTimestamp: Long? = null,
    val reminderNote: String = ""
)

data class CallStats(
    val totalCalls: Int = 0,
    val totalDurationSeconds: Long = 0,
    val incomingCount: Int = 0,
    val outgoingCount: Int = 0,
    val missedCount: Int = 0,
    val blockedCount: Int = 0,
    val topContacts: List<TopContactStat> = emptyList(),
    val busiestHour: Int = 14, // 0-23
    val missedPercentage: Float = 0f
)

data class TopContactStat(
    val nameOrNumber: String,
    val phoneNumber: String,
    val callCount: Int,
    val totalDurationSeconds: Long
)
