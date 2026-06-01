package com.example.data

import kotlinx.coroutines.flow.Flow

class InterviewRepository(private val database: AppDatabase) {
    private val interviewDao = database.interviewDao()
    private val messageDao = database.messageDao()

    val allInterviews: Flow<List<Interview>> = interviewDao.getAllInterviews()

    suspend fun getInterview(id: Long): Interview? {
        return interviewDao.getInterviewById(id)
    }

    suspend fun createInterview(jobTitle: String, difficulty: String, jobDescription: String): Long {
        val interview = Interview(
            jobTitle = jobTitle,
            difficulty = difficulty,
            jobDescription = jobDescription
        )
        return interviewDao.insertInterview(interview)
    }

    suspend fun updateInterview(interview: Interview) {
        interviewDao.updateInterview(interview)
    }

    suspend fun deleteInterview(id: Long) {
        interviewDao.deleteInterviewById(id)
        messageDao.deleteMessagesForInterview(id)
    }

    fun getMessages(interviewId: Long): Flow<List<MessageEntity>> {
        return messageDao.getMessagesForInterview(interviewId)
    }

    suspend fun saveMessage(message: MessageEntity): Long {
        return messageDao.insertMessage(message)
    }

    suspend fun clearAll() {
        interviewDao.deleteAllInterviews()
    }
}
