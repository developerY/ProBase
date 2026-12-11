package com.zoewave.probase.photodo.features.smartadvice.data

import com.zoewave.probase.applications.photodo.db.entity.ProjectDetails
import com.zoewave.probase.photodo.features.smartadvice.domain.ProjectAdvice
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@Serializable
private data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart>
)

@Serializable
private data class GeminiPart(
    val text: String
)

@Serializable
private data class GeminiGenerationConfig(
    val responseMimeType: String
)

@Serializable
private data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
    val error: GeminiError? = null
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiCandidateContent? = null
)

@Serializable
private data class GeminiCandidateContent(
    val parts: List<GeminiPart>? = null
)

@Serializable
private data class GeminiError(
    val message: String? = null
)

class SmartAdviceEngine @Inject constructor() {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { 
        ignoreUnknownKeys = true 
        coerceInputValues = true
    }

    suspend fun getAdvice(
        project: ProjectDetails,
        categoryName: String,
        apiKey: String,
        modelName: String = com.zoewave.probase.photodo.model.PhotoDoAiDefaults.DEFAULT_MODEL
    ): ProjectAdvice = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext ProjectAdvice(
                summary = "Error: API key is blank.",
                tips = listOf("Please provide a valid API key in settings.")
            )
        }
        
        val actualModelName = modelName.ifBlank { com.zoewave.probase.photodo.model.PhotoDoAiDefaults.DEFAULT_MODEL }
        
        val taskList = project.tasks.joinToString("\n") { "- ${it.text} (${if (it.isChecked) "Completed" else "Pending"})" }
        
        val promptText = """
                You are an expert project management consultant. Analyze this project and provide helpful advice.
                
                PROJECT CONTEXT:
                - Name: ${project.project.name}
                - Category: $categoryName
                - Budget: $${project.project.projectBudget}
                - Duration Estimate: ${project.project.notes ?: "Not specified"}
                - Tasks:
                $taskList
                
                GOAL:
                Provide a structured analysis including a summary, actionable tips, potential risks, budget/time optimization advice, and 3-5 suggested tasks the user might have missed.
                
                Respond ONLY with a valid JSON object matching this exact schema:
                {
                  "summary": "string",
                  "tips": ["string"],
                  "potentialRisks": ["string"],
                  "budgetAdvice": "string or null",
                  "timeAdvice": "string or null",
                  "suggestedChecklistItems": ["string"]
                }
            """.trimIndent()

        val requestDto = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = promptText)))),
            generationConfig = GeminiGenerationConfig(responseMimeType = "application/json")
        )
        
        val requestJson = json.encodeToString(GeminiRequest.serializer(), requestDto)

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$actualModelName:generateContent"

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(requestJson.toRequestBody("application/json".toMediaType()))
            .build()

        try {
            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string() ?: throw IllegalStateException("Empty HTTP response")
            
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val errorDto = json.decodeFromString<GeminiResponse>(responseBody)
                    errorDto.error?.message ?: response.message
                } catch (e: Exception) {
                    response.message
                }
                return@withContext ProjectAdvice(
                    summary = "Error getting advice: HTTP ${response.code} $errorMsg",
                    tips = listOf("Check your internet connection", "Ensure your API key is valid and has quota")
                )
            }
            
            val dto = json.decodeFromString<GeminiResponse>(responseBody)
            val textOutput = dto.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: throw IllegalStateException("Empty or malformed response from AI")
                
            json.decodeFromString<ProjectAdvice>(textOutput.trim())
        } catch (e: Exception) {
            ProjectAdvice(
                summary = "Error getting advice: ${e.localizedMessage}",
                tips = listOf("Check your internet connection", "Ensure your API key is valid")
            )
        }
    }

    suspend fun askQuestion(
        project: ProjectDetails,
        categoryName: String,
        question: String,
        apiKey: String,
        modelName: String = com.zoewave.probase.photodo.model.PhotoDoAiDefaults.DEFAULT_MODEL
    ): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "Error: API key is blank. Please provide a valid API key in settings."
        }
        val actualModelName = modelName.ifBlank { com.zoewave.probase.photodo.model.PhotoDoAiDefaults.DEFAULT_MODEL }

        val taskList = project.tasks.joinToString("\n") { "- ${it.text} (${if (it.isChecked) "Completed" else "Pending"})" }
        
        val promptText = """
                You are an expert project management consultant. Answer the user's question about their project.
                
                PROJECT CONTEXT:
                - Name: ${project.project.name}
                - Category: $categoryName
                - Budget: $${project.project.projectBudget}
                - Duration Estimate: ${project.project.notes ?: "Not specified"}
                - Tasks:
                $taskList
                
                USER QUESTION:
                $question
                
                Respond with a helpful, concise answer.
            """.trimIndent()
            
        val requestDto = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = promptText))))
        )
        
        val requestJson = json.encodeToString(GeminiRequest.serializer(), requestDto)

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$actualModelName:generateContent"

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(requestJson.toRequestBody("application/json".toMediaType()))
            .build()

        try {
            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string() ?: throw IllegalStateException("Empty HTTP response")
            
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val errorDto = json.decodeFromString<GeminiResponse>(responseBody)
                    errorDto.error?.message ?: response.message
                } catch (e: Exception) {
                    response.message
                }
                return@withContext "Error: HTTP ${response.code} $errorMsg"
            }
            
            val dto = json.decodeFromString<GeminiResponse>(responseBody)
            val textOutput = dto.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            textOutput ?: "No response from AI"
        } catch (e: Exception) {
            "Error: ${e.localizedMessage}"
        }
    }
}
