package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.api.GeminiResponse
import com.example.data.*
import com.example.ui.speech.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

enum class Screen {
    WELCOME, SETUP, INTERACTIVE_SESSION, REPORT_CARD, PRONUNCIATION_LAB
}

class InterviewViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "InterviewViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val repository = InterviewRepository(database)

    // Speech and audio helpers
    val speechHelper = SpeechHelper(application.applicationContext)
    val ttsHelper = TtsHelper(application.applicationContext)

    // Navigation and screen management
    private val _currentScreen = MutableStateFlow(Screen.WELCOME)
    val currentScreen: StateFlow<Screen> = _currentScreen

    // Welcome Screen Data
    val pastInterviews: StateFlow<List<Interview>> = repository.allInterviews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active streak calculated reactively
    val currentStreak: StateFlow<Int> = pastInterviews.map { interviews ->
        calculateStreak(interviews)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Setup state
    val selectedDifficulty = MutableStateFlow("Medio") // "Fácil", "Medio", "Difícil"
    val selectedJobTitle = MutableStateFlow("Ingeniero de Software")
    val customJobTitle = MutableStateFlow("Ingeniero de Software")
    val customJobDescription = MutableStateFlow("Desarrollador fullstack con experiencia en Git, APIs REST y bases de datos.")

    val predefinedJobs = listOf(
        "Ingeniero de Software" to "Desarrollador fullstack con experiencia en Git, APIs REST y bases de datos.",
        "Representante de Ventas" to "Especialista en atención al cliente, negociación de contratos y cierre de leads.",
        "Traductor / Intérprete" to "Traducción simultánea español-inglés, redacción de informes y redacción técnica.",
        "Gerente de Recursos Humanos" to "Gerencia de talento humano, reclutamiento corporativo, relaciones laborales y compensaciones.",
        "Asistente Administrativo" to "Organización de agenda, redacción de correspondencia formal y atención telefónica bilingüe."
    )

    // Active session state
    private val _currentInterview = MutableStateFlow<Interview?>(null)
    val currentInterview: StateFlow<Interview?> = _currentInterview

    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _apiError = MutableStateFlow<String?>(null)
    val apiError: StateFlow<String?> = _apiError

    // User text inputs during session
    val currentTranscriptContent = speechHelper.recognizedText

    // Voice practice state (Pronunciation Practice laboratory)
    private val _practiceTargetText = MutableStateFlow("Me gustaría trabajar con ustedes debido a su cultura de innovación.")
    val practiceTargetText: StateFlow<String> = _practiceTargetText

    private val _practiceResult = MutableStateFlow<PronunciationScorer.ScoreResult?>(null)
    val practiceResult: StateFlow<PronunciationScorer.ScoreResult?> = _practiceResult

    private val _isPracticingSpeech = MutableStateFlow(false)
    val isPracticingSpeech: StateFlow<Boolean> = _isPracticingSpeech

    fun setScreen(screen: Screen) {
        _currentScreen.value = screen
        if (screen != Screen.INTERACTIVE_SESSION) {
            speechHelper.stopListening()
            ttsHelper.stop()
        }
    }

    fun selectPredefinedJob(pair: Pair<String, String>) {
        selectedJobTitle.value = pair.first
        customJobTitle.value = pair.first
        customJobDescription.value = pair.second
    }

    fun startNewInterview() {
        val title = if (customJobTitle.value.isNotEmpty()) customJobTitle.value else selectedJobTitle.value
        val description = if (customJobDescription.value.isNotEmpty()) customJobDescription.value else "Simulación de entrevista general."
        
        viewModelScope.launch {
            _isLoading.value = true
            _apiError.value = null
            
            val interviewId = repository.createInterview(
                jobTitle = title,
                difficulty = selectedDifficulty.value,
                jobDescription = description
            )
            
            val interviewObj = repository.getInterview(interviewId)
            _currentInterview.value = interviewObj
            _messages.value = emptyList()
            
            // Go to interview practice arena
            setScreen(Screen.INTERACTIVE_SESSION)

            // Contact Gemini for the opener Turn
            fetchNextTurn(interviewId, emptyList())
        }
    }

    fun resumeInterview(interview: Interview) {
        _currentInterview.value = interview
        _isLoading.value = true
        _apiError.value = null
        
        viewModelScope.launch {
            repository.getMessages(interview.id).collectLatest { fetchedMessages ->
                _messages.value = fetchedMessages
                _isLoading.value = false
                setScreen(Screen.INTERACTIVE_SESSION)
            }
        }
    }

    fun sendUserAnswer(typedAnswer: String? = null) {
        val interview = _currentInterview.value ?: return
        val textToSend = typedAnswer ?: currentTranscriptContent.value
        if (textToSend.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            _apiError.value = null

            // User spoke -> evaluate spoken score as a placeholder base pronunciation feedback
            var spokenPronunciationScore: Int? = null
            if (typedAnswer == null && currentTranscriptContent.value.isNotEmpty()) {
                spokenPronunciationScore = calculateSpokenFluencyScore(currentTranscriptContent.value)
            }

            // Save user message to database
            val userMsg = MessageEntity(
                interviewId = interview.id,
                role = "user",
                text = textToSend,
                originalText = if (typedAnswer == null) currentTranscriptContent.value else null,
                pronunciationScore = spokenPronunciationScore
            )
            repository.saveMessage(userMsg)

            // Append word locally to screen flow instantly
            val updatedHistory = _messages.value + userMsg
            _messages.value = updatedHistory

            // Clear mic listeners
            speechHelper.stopListening()

            // Query HR manager
            fetchNextTurn(interview.id, updatedHistory)
        }
    }

    private fun calculateSpokenFluencyScore(text: String): Int {
        val words = text.split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
        if (words < 4) return 65
        if (words < 10) return 85
        return 98
    }

    private suspend fun fetchNextTurn(interviewId: Long, history: List<MessageEntity>) {
        val interview = _currentInterview.value ?: return
        
        _isLoading.value = true
        val response = GeminiClient.getNextInterviewTurn(
            jobTitle = interview.jobTitle,
            difficulty = interview.difficulty,
            jobDescription = interview.jobDescription,
            history = history
        )

        if (response != null) {
            // Save model turn
            val interviewerMsg = MessageEntity(
                interviewId = interviewId,
                role = "interviewer",
                text = response.nextQuestion,
                translation = response.questionTranslation,
                grammarCorrection = response.grammarCorrection,
                grammarScore = response.grammarScore,
                suggestedPhrasing = response.suggestedPhrasing,
                pronunciationBreakdown = response.pronunciationGuide,
                pronunciationScore = response.vocabularyScore
            )
            repository.saveMessage(interviewerMsg)
            _messages.value = _messages.value + interviewerMsg

            // TTS Read Aloud Question
            ttsHelper.speak(response.nextQuestion)

            // Refresh progress ratings
            recalculateInterviewScores(interview, _messages.value)
        } else {
            _apiError.value = "La conexión con Gemini AI falló. Por favor, asegúrate de haber configurado tu API Key en AI Studio."
        }
        _isLoading.value = false
    }

    private suspend fun recalculateInterviewScores(interview: Interview, currentHistory: List<MessageEntity>) {
        val feedbackTurns = currentHistory.filter { it.role == "interviewer" && it.grammarScore != null }
        if (feedbackTurns.isEmpty()) return

        val avgGrammar = feedbackTurns.sumOf { it.grammarScore ?: 100 } / feedbackTurns.size
        // Vocabulary mapping through pronunciationScore column representing accuracy
        val avgVocab = feedbackTurns.sumOf { it.pronunciationScore ?: 100 } / feedbackTurns.size
        
        // Pronunciation average calculated from actual recorded Speech recognitions
        val spokenTurns = currentHistory.filter { it.role == "user" && it.pronunciationScore != null }
        val avgPron = if (spokenTurns.isNotEmpty()) {
            spokenTurns.sumOf { it.pronunciationScore ?: 100 } / spokenTurns.size
        } else {
            82 // placeholder baseline
        }

        val overall = (avgGrammar + avgVocab + avgPron) / 3

        val updated = interview.copy(
            grammarScore = avgGrammar,
            pronunciationScore = avgPron,
            overallScore = overall,
            isCompleted = currentHistory.size >= 8 // Completes after 4 dialog cycles
        )
        repository.updateInterview(updated)
        _currentInterview.value = updated
    }

    fun completeInterviewNow() {
        val interview = _currentInterview.value ?: return
        viewModelScope.launch {
            val updated = interview.copy(isCompleted = true)
            repository.updateInterview(updated)
            _currentInterview.value = updated
            setScreen(Screen.REPORT_CARD)
        }
    }

    fun deletePastInterview(interview: Interview) {
        viewModelScope.launch {
            repository.deleteInterview(interview.id)
        }
    }

    // Pronunciation practice lab methods
    fun setPracticeText(text: String) {
        _practiceTargetText.value = text
        _practiceResult.value = null
    }

    fun speakPracticeTarget() {
        ttsHelper.speak(_practiceTargetText.value)
    }

    fun startPracticeListening() {
        _isPracticingSpeech.value = true
        speechHelper.startListening()
    }

    fun stopPracticeListeningAndScore() {
        speechHelper.stopListening()
        _isPracticingSpeech.value = false
        
        viewModelScope.launch {
            kotlinx.coroutines.delay(650) // delay to guarantee transcription completion
            val spoken = speechHelper.recognizedText.value
            val result = PronunciationScorer.scoreAndCompare(_practiceTargetText.value, spoken)
            _practiceResult.value = result
        }
    }

    private fun calculateStreak(interviews: List<Interview>): Int {
        if (interviews.isEmpty()) return 0
        
        // Sort interview times
        val dates = interviews.map {
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.timestamp
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }.distinct().sortedDescending()

        if (dates.isEmpty()) return 0

        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = todayCal.timeInMillis
        val yesterday = today - 24 * 60 * 60 * 1000

        // Streak holds if there was active work today or yesterday
        if (dates[0] != today && dates[0] != yesterday) {
            return 0
        }

        var streak = 1
        var currentDay = dates[0]
        
        for (i in 1 until dates.size) {
            val diff = currentDay - dates[i]
            if (diff == 24L * 60 * 60 * 1000) {
                streak++
                currentDay = dates[i]
            } else if (diff > 24L * 60 * 60 * 1000) {
                break
            }
        }
        return streak
    }

    override fun onCleared() {
        super.onCleared()
        speechHelper.destroy()
        ttsHelper.shutdown()
    }
}
