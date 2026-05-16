package com.ravetech.drive.domain

import android.content.Context
import android.speech.tts.TextToSpeech
import com.ravetech.drive.BuildConfig
import com.ravetech.drive.domain.model.RaceRun
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ClaudeMessage(val role: String, val content: String)

@Serializable
private data class ClaudeRequest(
    val model: String,
    val max_tokens: Int,
    val system: String,
    val messages: List<ClaudeMessage>
)

@Serializable
private data class ClaudeContentBlock(val type: String, val text: String)

@Serializable
private data class ClaudeResponse(val content: List<ClaudeContentBlock>)

@Singleton
class RaceCommentator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val httpClient: HttpClient
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            tts?.language = Locale.US
        }
    }

    fun announceSplit(label: String, seconds: Double) {
        if (!ttsReady) return
        val text = "$label: ${String.format("%.2f", seconds)} seconds"
        tts?.speak(text, TextToSpeech.QUEUE_ADD, null, null)
    }

    fun announceRunComplete(run: RaceRun, personalBest: RaceRun?) {
        scope.launch {
            delay(3000)
            try {
                val pbText = if (personalBest != null && personalBest.id != run.id) {
                    "Personal best was ${String.format("%.3f", personalBest.et)} seconds" +
                        (personalBest.trapSpeedKph?.let { " at ${String.format("%.1f", it)} km/h trap." } ?: ".")
                } else "This is a new personal best!"

                val userPrompt = buildString {
                    append("Run complete. ET: ${String.format("%.3f", run.et)}s. ")
                    run.trapSpeedKph?.let { append("Trap speed: ${String.format("%.1f", it)} km/h. ") }
                    run.split60ft?.let { append("60ft: ${String.format("%.3f", it)}s. ") }
                    run.split330ft?.let { append("330ft: ${String.format("%.3f", it)}s. ") }
                    run.split660ft?.let { append("660ft: ${String.format("%.3f", it)}s. ") }
                    run.time0to60?.let { append("0-60 km/h: ${String.format("%.2f", it)}s. ") }
                    run.time0to100?.let { append("0-100 km/h: ${String.format("%.2f", it)}s. ") }
                    append(pbText)
                }

                val request = ClaudeRequest(
                    model = "claude-sonnet-4-20250514",
                    max_tokens = 120,
                    system = "You are a drag racing coach. 1-2 spoken sentences only. No symbols or formatting. Reference specific split times.",
                    messages = listOf(ClaudeMessage("user", userPrompt))
                )

                val response: ClaudeResponse = httpClient.post("https://api.anthropic.com/v1/messages") {
                    header("x-api-key", BuildConfig.ANTHROPIC_API_KEY)
                    header("anthropic-version", "2023-06-01")
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }.body()

                val text = response.content.firstOrNull { it.type == "text" }?.text ?: return@launch
                tts?.speak(text, TextToSpeech.QUEUE_ADD, null, null)
            } catch (_: Exception) {
                // API call failed silently — don't crash the run flow
            }
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
