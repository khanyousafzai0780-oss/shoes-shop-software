package com.example.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class VoiceAiDecision(
    val replyText: String,
    val actionType: String,
    val requiresConfirmation: Boolean,
    val targetRoomNumber: String,
    val targetTableNumber: String,
    val targetGuestQuery: String,
    val targetRoute: String,
    val orderItemsText: String
)

class VoiceAiRepository {
    private val decisionSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(description = "Natural concise spoken & written response in Urdu or English matching the user's language"),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "NONE",
                    "NAVIGATE",
                    "CHECK_IN_ROOM",
                    "CHECK_OUT_ROOM",
                    "CREATE_ORDER",
                    "PRINT_GUEST_BILL",
                    "SEARCH_GUEST",
                    "OPEN_NEW_BOOKING"
                ),
                description = "Action to perform in the app"
            ),
            "requiresConfirmation" to Schema.boolean(description = "True for any state-changing or billing action like check-in, check-out, create order, or print bill"),
            "targetRoomNumber" to Schema.string(description = "Room number if mentioned, otherwise empty string"),
            "targetTableNumber" to Schema.string(description = "Table number if mentioned, otherwise empty string"),
            "targetGuestQuery" to Schema.string(description = "Guest name/phone/CNIC if mentioned, otherwise empty string"),
            "targetRoute" to Schema.string(description = "Screen route if NAVIGATE: dashboard, rooms, pos, ops, settings, or empty"),
            "orderItemsText" to Schema.string(description = "Comma-separated items like '2x Biryani, 1x Chai' if CREATE_ORDER, else empty")
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = decisionSchema
            }
        )
    }

    suspend fun processCommand(
        utterance: String,
        preferredLang: String,
        liveContextSummary: String
    ): Result<VoiceAiDecision> {
        return try {
            val prompt = """
                You are the bilingual (Urdu + English) voice assistant for "Mehmaan", a Pakistani Hotel & Restaurant Management app.
                User's UI language: $preferredLang (if 'ur', prefer clear Urdu script; if user speaks Roman Urdu or English, reply naturally in the matching language).
                
                LIVE HOTEL & RESTAURANT DATABASE SNAPSHOT:
                $liveContextSummary
                
                USER UTTERANCE:
                "$utterance"
                
                Instructions:
                - Answer questions directly using ONLY the real numbers and names from the live database snapshot above.
                - For commands like "Room number 5 check-in karo" / "کمرہ نمبر 101 چیک ان کرو", set actionType="CHECK_IN_ROOM", targetRoomNumber="...", requiresConfirmation=true.
                - For "Check out room 101", set actionType="CHECK_OUT_ROOM", targetRoomNumber="...", requiresConfirmation=true.
                - For "Table 3 ke liye 2 biryani aur 1 chai add karo", set actionType="CREATE_ORDER", targetTableNumber="3", orderItemsText="2x Biryani, 1x Chai", requiresConfirmation=true.
                - For "Guest Ahmed ka bill print karo", set actionType="PRINT_GUEST_BILL", targetGuestQuery="Ahmed", requiresConfirmation=true.
                - For "Naya booking banao", set actionType="OPEN_NEW_BOOKING", requiresConfirmation=false.
                - For "Aaj ki sales dikhao" or "Who is checking out today?", answer clearly with exact PKR amounts/names and set actionType="NONE" (or "NAVIGATE" to "ops"/"dashboard" if they explicitly asked to open a screen).
                - Keep replyText short (1-2 sentences) so it reads aloud cleanly via Text-to-Speech.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val raw = response.text ?: return Result.failure(IllegalStateException("Empty AI response"))
            val json = JSONObject(raw)
            Result.success(
                VoiceAiDecision(
                    replyText = json.optString("replyText", ""),
                    actionType = json.optString("actionType", "NONE"),
                    requiresConfirmation = json.optBoolean("requiresConfirmation", false),
                    targetRoomNumber = json.optString("targetRoomNumber", ""),
                    targetTableNumber = json.optString("targetTableNumber", ""),
                    targetGuestQuery = json.optString("targetGuestQuery", ""),
                    targetRoute = json.optString("targetRoute", ""),
                    orderItemsText = json.optString("orderItemsText", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e("VoiceAiRepo", "Gemini voice command timed out", e)
            Result.failure(Exception("Voice assistant timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("VoiceAiRepo", "Gemini voice command failed", e)
            Result.failure(e)
        }
    }
}
