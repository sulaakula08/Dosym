package kz.dosym.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ---- Reminder ----
@JsonClass(generateAdapter = true)
data class ReminderParseRequest(val text: String, val lang: String)

@JsonClass(generateAdapter = true)
data class ReminderParseResponse(
    val title: String,
    val datetime: String?,
    val recurrence: String = "none",
    val type: String = "reminder",
)

// ---- Document ----
@JsonClass(generateAdapter = true)
data class DocumentRequest(
    val imageBase64: String,
    val mimeType: String,
    val lang: String,
)

@JsonClass(generateAdapter = true)
data class DocumentResponse(
    val docType: String,
    val summary: String,
    val deadline: String?,
    val amount: String?,
    val actions: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
)

// ---- Letter ----
@JsonClass(generateAdapter = true)
data class LetterRequest(
    val kind: String,
    val details: String,
    val tone: String = "formal",
    val lang: String,
)

@JsonClass(generateAdapter = true)
data class LetterResponse(val text: String)

// ---- Chat ----
@JsonClass(generateAdapter = true)
data class ChatMessage(val role: String, val text: String)

@JsonClass(generateAdapter = true)
data class ChatRequest(val messages: List<ChatMessage>, val lang: String)

@JsonClass(generateAdapter = true)
data class ChatResponse(val reply: String)

// ---- Agent ----
@JsonClass(generateAdapter = true)
data class AgentRequest(val messages: List<ChatMessage>, val lang: String)

/**
 * An action Досым decided to take that only the device can carry out —
 * reminders live in Room and AlarmManager, so the backend hands them back here.
 */
@JsonClass(generateAdapter = true)
data class AgentAction(
    val name: String,
    val args: AgentActionArgs = AgentActionArgs(),
)

@JsonClass(generateAdapter = true)
data class AgentActionArgs(
    val title: String? = null,
    val datetime: String? = null,
    val recurrence: String? = null,
    val when_: String? = null,
)

@JsonClass(generateAdapter = true)
data class AgentResponse(
    val reply: String,
    val actions: List<AgentAction> = emptyList(),
)

// ---- Google ----
@JsonClass(generateAdapter = true)
data class GoogleStatus(val connected: Boolean, val configured: Boolean)

@JsonClass(generateAdapter = true)
data class GmailSummaryResponse(val summary: String, val count: Int = 0)
