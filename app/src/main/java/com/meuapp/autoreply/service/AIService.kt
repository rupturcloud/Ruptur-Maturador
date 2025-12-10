package com.meuapp.autoreply.service

import android.util.Log
import com.meuapp.autoreply.data.model.AIProvider
import com.meuapp.autoreply.data.model.MessageLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Represents a message in the conversation history for AI context
 */
data class ConversationMessage(
    val role: String, // "user" or "assistant"
    val content: String
)

/**
 * Service for generating AI-powered responses using OpenAI or Groq APIs
 */
class AIService {

    companion object {
        private const val TAG = "AIService"

        private const val OPENAI_API_URL = "https://api.openai.com/v1/chat/completions"
        private const val GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions"

        private const val DEFAULT_OPENAI_MODEL = "gpt-3.5-turbo"
        private const val DEFAULT_GROQ_MODEL = "llama-3.1-8b-instant"

        /**
         * Convert MessageLog history to conversation messages for AI context
         */
        fun buildConversationHistory(logs: List<MessageLog>): List<ConversationMessage> {
            // Logs are in DESC order (newest first), we need ASC for conversation flow
            return logs.reversed().flatMap { log ->
                listOf(
                    ConversationMessage("user", log.receivedMessage),
                    ConversationMessage("assistant", log.sentReply)
                )
            }
        }
    }

    /**
     * Generate a response using AI
     *
     * @param provider The AI provider (OpenAI or Groq)
     * @param apiKey The API key for the provider
     * @param systemPrompt The system prompt to guide the AI behavior
     * @param contactName The name of the contact who sent the message
     * @param userMessage The message received from the user
     * @param conversationHistory Previous messages in the conversation for context
     * @param model Optional model override
     * @return The AI-generated response, or null if failed
     */
    suspend fun generateResponse(
        provider: AIProvider,
        apiKey: String,
        systemPrompt: String,
        contactName: String,
        userMessage: String,
        conversationHistory: List<ConversationMessage> = emptyList(),
        model: String? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            val apiUrl = when (provider) {
                AIProvider.OPENAI -> OPENAI_API_URL
                AIProvider.GROQ -> GROQ_API_URL
            }

            val defaultModel = when (provider) {
                AIProvider.OPENAI -> DEFAULT_OPENAI_MODEL
                AIProvider.GROQ -> DEFAULT_GROQ_MODEL
            }

            val finalModel = model?.takeIf { it.isNotBlank() } ?: defaultModel

            // Build the enhanced system prompt with context
            val enhancedSystemPrompt = buildString {
                append(systemPrompt)
                append("\n\n")
                append("INSTRUÇÕES IMPORTANTES:")
                append("\n- Nome do contato: $contactName")
                append("\n- Esta é uma conversa via WhatsApp")
                append("\n- Responda de forma natural, humana e amigável")
                append("\n- Mantenha consistência com o que já foi dito na conversa")
                append("\n- Seja conciso (máximo 2-3 frases)")
                append("\n- NÃO se repita, continue a conversa de forma fluida")
                append("\n- Se já se apresentou ou disse algo, não repita")
                if (conversationHistory.isNotEmpty()) {
                    append("\n- Você já está conversando com esta pessoa, veja o histórico abaixo")
                }
            }

            // Build request body with conversation history
            val messagesArray = JSONArray().apply {
                // System prompt first
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", enhancedSystemPrompt)
                })

                // Add conversation history for context
                for (msg in conversationHistory) {
                    put(JSONObject().apply {
                        put("role", msg.role)
                        put("content", msg.content)
                    })
                }

                // Current user message
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userMessage)
                })
            }

            Log.d(TAG, "Sending ${conversationHistory.size} history messages + current message")

            val requestBody = JSONObject().apply {
                put("model", finalModel)
                put("messages", messagesArray)
                put("max_tokens", 256)
                put("temperature", 0.8)
            }

            Log.d(TAG, "Calling $provider API with model: $finalModel")
            Log.d(TAG, "User message: $userMessage")

            // Make HTTP request
            val url = URL(apiUrl)
            val connection = url.openConnection() as HttpURLConnection

            connection.apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
                doOutput = true
                connectTimeout = 30000
                readTimeout = 30000
            }

            // Write request body
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(requestBody.toString())
                writer.flush()
            }

            // Read response
            val responseCode = connection.responseCode
            Log.d(TAG, "Response code: $responseCode")

            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use(BufferedReader::readText)
                val jsonResponse = JSONObject(response)

                val choices = jsonResponse.getJSONArray("choices")
                if (choices.length() > 0) {
                    val message = choices.getJSONObject(0).getJSONObject("message")
                    val content = message.getString("content").trim()
                    Log.d(TAG, "AI Response: $content")
                    return@withContext content
                }
            } else {
                val errorStream = connection.errorStream
                val errorResponse = errorStream?.bufferedReader()?.use(BufferedReader::readText)
                Log.e(TAG, "API Error: $responseCode - $errorResponse")
            }

            connection.disconnect()
            null

        } catch (e: Exception) {
            Log.e(TAG, "Error generating AI response", e)
            null
        }
    }

    /**
     * Test the API connection with a simple request
     */
    suspend fun testConnection(
        provider: AIProvider,
        apiKey: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = generateResponse(
                provider = provider,
                apiKey = apiKey,
                systemPrompt = "Responda apenas 'OK' para confirmar que está funcionando.",
                contactName = "Teste",
                userMessage = "Teste de conexão"
            )
            response != null
        } catch (e: Exception) {
            Log.e(TAG, "Connection test failed", e)
            false
        }
    }
}
