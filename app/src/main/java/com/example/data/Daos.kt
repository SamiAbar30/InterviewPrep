package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface InterviewDao {
    @Query("SELECT * FROM interviews ORDER BY timestamp DESC")
    fun getAllInterviews(): Flow<List<Interview>>

    @Query("SELECT * FROM interviews WHERE id = :id")
    suspend fun getInterviewById(id: Long): Interview?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterview(interview: Interview): Long

    @Update
    suspend fun updateInterview(interview: Interview)

    @Query("DELETE FROM interviews WHERE id = :id")
    suspend fun deleteInterviewById(id: Long)

    @Query("DELETE FROM interviews")
    suspend fun deleteAllInterviews()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE interviewId = :interviewId ORDER BY timestamp ASC")
    fun getMessagesForInterview(interviewId: Long): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("DELETE FROM messages WHERE interviewId = :interviewId")
    suspend fun deleteMessagesForInterview(interviewId: Long)
}
