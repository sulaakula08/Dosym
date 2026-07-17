package kz.dosym.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/** Retrofit interface to the Dosym backend proxy. */
interface DosymApi {

    @POST("v1/reminder/parse")
    suspend fun parseReminder(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
        @Body body: ReminderParseRequest,
    ): ReminderParseResponse

    @POST("v1/document/explain")
    suspend fun explainDocument(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
        @Body body: DocumentRequest,
    ): DocumentResponse

    @POST("v1/letter/generate")
    suspend fun generateLetter(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
        @Body body: LetterRequest,
    ): LetterResponse

    @POST("v1/chat")
    suspend fun chat(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
        @Body body: ChatRequest,
    ): ChatResponse

    /** Agent turn: Досым may reply, may act, may do both. */
    @POST("v1/agent")
    suspend fun agent(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
        @Body body: AgentRequest,
    ): AgentResponse

    @GET("v1/google/status")
    suspend fun googleStatus(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
    ): GoogleStatus

    @GET("v1/gmail/summary")
    suspend fun gmailSummary(
        @Header("x-device-id") deviceId: String,
        @Header("x-plan") plan: String,
        @Query("lang") lang: String,
    ): GmailSummaryResponse
}
