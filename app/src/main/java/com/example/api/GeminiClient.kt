package com.example.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.MessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun getNextInterviewTurn(
        jobTitle: String,
        difficulty: String,
        jobDescription: String,
        history: List<MessageEntity>
    ): GeminiResponse? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is not set or placeholder!")
            return@withContext null
        }

        val url = "$BASE_URL?key=$apiKey"

        try {
            // Build contents array
            val contentsArray = JSONArray()

            for (msg in history) {
                val role = if (msg.role == "user") "user" else "model"
                val partObj = JSONObject().put("text", msg.text)
                val textArray = JSONArray().put(partObj)
                val contentObj = JSONObject()
                    .put("role", role)
                    .put("parts", textArray)
                contentsArray.put(contentObj)
            }

            // If history is empty, prompt model to start the interview
            if (contentsArray.length() == 0) {
                val promptText = "Iniciemos la entrevista. Preséntate como el entrevistador y hazme la primera pregunta."
                val partObj = JSONObject().put("text", promptText)
                val textArray = JSONArray().put(partObj)
                val contentObj = JSONObject()
                    .put("role", "user")
                    .put("parts", textArray)
                contentsArray.put(contentObj)
            }

            // Build system instruction
            val sysInstructionText = """
                Eres un entrevistador y especialista de Recursos Humanos profesional. Estás llevando a cabo una entrevista de trabajo simulada en español. 
                Deberás adaptarte estrictamente al puesto de trabajo y descripción de puesto provistos.
                
                Detalles del puesto:
                - Puesto: $jobTitle
                - Descripción: $jobDescription
                - Nivel de dificultad: $difficulty (Fácil = vocabulario simple, respuestas amigables e indicaciones adicionales; Medio = ritmo y preguntas estándar de recursos humanos; Difícil = preguntas conductuales retadoras, vocabulario corporativo, racha de preguntas técnicas rápidas y un tono muy profesional).

                Debes hablar SIEMPRE en español en el campo "nextQuestion". 
                Evalúa detalladamente los errores gramaticales o de vocabulario que cometa el usuario en su respuesta anterior (si hay una respuesta previa en el historial).
                
                Tu respuesta DEBE ser un objeto JSON con la estructura exacta:
                {
                  "nextQuestion": "Tu siguiente pregunta de entrevista en español",
                  "questionTranslation": "English translation of your next question",
                  "grammarCorrection": "Análisis constructivo en inglés de los errores gramaticales o sugerencias de mejora del último mensaje del usuario. Indica errores comunes y explica por qué. Deja vacío si es la primera pregunta de la sesión.",
                  "grammarScore": 100, // Puntuación de gramática (0-100) de la última respuesta del usuario. Pon 100 si es la primera pregunta de la sesión.
                  "vocabularyScore": 100, // Puntuación del vocabulario utilizado (0-100). Pon 100 si es la primera pregunta.
                  "suggestedPhrasing": "Una versión ideal, natural y pulida en español de cómo el usuario pudo haber expresado su idea anterior en el entorno corporativo. Deja vacío si es la primera pregunta.",
                  "pronunciationGuide": "Guía en inglés con consejos específicos de pronunciación para las palabras más difíciles de tu siguiente pregunta (por ejemplo, el sonido de la j, doble r 'rr', la h silenciosa, etc.), junto con separación silábica."
                }
            """.trimIndent()

            val sysPartObj = JSONObject().put("text", sysInstructionText)
            val sysTextArray = JSONArray().put(sysPartObj)
            val systemInstructionObj = JSONObject().put("parts", sysTextArray)

            // Build generation config for JSON
            val generationConfigObj = JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", 0.7)

            // Main Request Body
            val requestBodyObj = JSONObject()
                .put("contents", contentsArray)
                .put("systemInstruction", systemInstructionObj)
                .put("generationConfig", generationConfigObj)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestBodyObj.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Request failed: Code ${response.code}, Message: ${response.message}")
                    return@withContext null
                }

                val responseBody = response.body?.string() ?: return@withContext null
                Log.d(TAG, "Raw Response: $responseBody")

                val jsonResponse = JSONObject(responseBody)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.optJSONObject("content")
                    if (contentObj != null) {
                        val parts = contentObj.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val rawText = parts.getJSONObject(0).optString("text") ?: ""
                            Log.d(TAG, "AI Parsed Raw Text: $rawText")
                            
                            // Parse JSON result from AI text
                            val resultObj = JSONObject(rawText.trim())
                            return@withContext GeminiResponse(
                                nextQuestion = resultObj.optString("nextQuestion", ""),
                                questionTranslation = resultObj.optString("questionTranslation", ""),
                                grammarCorrection = resultObj.optString("grammarCorrection", "").takeIf { it.isNotEmpty() },
                                grammarScore = resultObj.optInt("grammarScore", 100),
                                vocabularyScore = resultObj.optInt("vocabularyScore", 100),
                                suggestedPhrasing = resultObj.optString("suggestedPhrasing", "").takeIf { it.isNotEmpty() },
                                pronunciationGuide = resultObj.optString("pronunciationGuide", "")
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during API invocation", e)
        }
        return@withContext null
    }
}

data class GeminiResponse(
    val nextQuestion: String,
    val questionTranslation: String,
    val grammarCorrection: String?,
    val grammarScore: Int,
    val vocabularyScore: Int,
    val suggestedPhrasing: String?,
    val pronunciationGuide: String
)
