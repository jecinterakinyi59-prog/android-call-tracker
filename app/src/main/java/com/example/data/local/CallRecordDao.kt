package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CallRecordDao {

    @Query("SELECT * FROM call_records ORDER BY timestamp DESC")
    fun getAllCallRecords(): Flow<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE phoneNumber = :phoneNumber ORDER BY timestamp DESC")
    fun getCallRecordsByNumber(phoneNumber: String): Flow<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE isBlocked = 1 GROUP BY phoneNumber ORDER BY timestamp DESC")
    fun getBlockedCallers(): Flow<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE isSpamFlagged = 1 ORDER BY timestamp DESC")
    fun getSpamFlaggedRecords(): Flow<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE hasReminder = 1 ORDER BY reminderTimestamp ASC")
    fun getRecordsWithReminders(): Flow<List<CallRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallRecord(record: CallRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCallRecords(records: List<CallRecordEntity>)

    @Update
    suspend fun updateCallRecord(record: CallRecordEntity)

    @Query("DELETE FROM call_records WHERE id = :id")
    suspend fun deleteCallRecordById(id: Long)

    @Query("DELETE FROM call_records")
    suspend fun clearAllCallRecords()

    @Query("UPDATE call_records SET isBlocked = :isBlocked WHERE phoneNumber = :phoneNumber")
    suspend fun setBlockedStatusForNumber(phoneNumber: String, isBlocked: Boolean)

    @Query("UPDATE call_records SET isSpamFlagged = :isSpamFlagged WHERE phoneNumber = :phoneNumber")
    suspend fun setSpamStatusForNumber(phoneNumber: String, isSpamFlagged: Boolean)
}
