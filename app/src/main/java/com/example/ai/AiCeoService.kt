package com.example.ai

import android.util.Log
import com.example.data.model.AiEmployee
import com.example.data.model.AiEmployeeSpecialty
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCeoService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ExecutiveAuditReport(
    val healthScore: Int,
    val growthStage: String,
    val headline: String,
    val bugsAndRisks: List<String>,
    val growthPlaybook: List<String>,
    val recommendedReferralBonus: Long?,
    val recommendedMinDeposit: Long?
)

data class EmployeeDraft(
    val name: String,
    val roleTitle: String,
    val specialty: AiEmployeeSpecialty,
    val instructions: String
)

class AiCeoService {

    private val systemPrompt = content {
        text(
            "You are the AI CEO of Fire8, an esports Free Fire tournament app (Full Map & Clash Squad) " +
                "operating in Nepal with eSewa deposits/withdrawals, Bank QR deposits, referral bonuses, " +
                "proof verification, and Admin/Staff moderation. Give sharp, practical, concise, data-driven " +
                "advice based ONLY on the real Fire8 live snapshot provided. Never invent fake metrics or claim " +
                "you silently modified server code; instead provide exact bug diagnoses, config recommendations, " +
                "and actionable playbooks the Admin can apply immediately."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "healthScore" to Schema.integer(description = "Overall app health and growth readiness score from 0 to 100"),
            "growthStage" to Schema.string(description = "Short 2-word stage label such as Early Launch, Building Momentum, Scaling Fast, or Needs Fix"),
            "headline" to Schema.string(description = "Sharp 1-sentence executive summary of Fire8 right now"),
            "bugsAndRisks" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 concrete bugs, queue bottlenecks, or operational risks with exact fix steps"
            ),
            "growthPlaybook" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 high-ROI growth moves to acquire and retain Free Fire players"
            ),
            "recommendedReferralBonus" to Schema.integer(description = "Recommended referral bonus in INR (0-100)", nullable = true),
            "recommendedMinDeposit" to Schema.integer(description = "Recommended minimum deposit in INR (10-500)", nullable = true)
        ),
        optionalProperties = listOf("recommendedReferralBonus", "recommendedMinDeposit")
    )

    private val employeeSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Short memorable AI employee name, e.g. Growth Pulse AI"),
            "roleTitle" to Schema.string(description = "Concise job title under 50 characters"),
            "specialty" to Schema.enumeration(
                values = AiEmployeeSpecialty.entries.map { it.key },
                description = "Best matching specialty"
            ),
            "instructions" to Schema.string(description = "Clear actionable mission prompt (2-4 sentences) describing how this AI employee helps Fire8")
        )
    )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryAuditModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, auditSchema) }
    private val fallbackAuditModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, auditSchema) }

    private val primaryEmployeeModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, employeeSchema) }
    private val fallbackEmployeeModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, employeeSchema) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun runExecutiveAudit(snapshotText: String): ExecutiveAuditReport {
        val prompt = buildString {
            appendLine("Analyze this live Fire8 esports app snapshot and return a sharp executive audit.")
            appendLine("Prioritize concrete bug/bottleneck fixes first, then practical growth moves.")
            appendLine()
            appendLine(snapshotText)
        }
        val rawJson = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI CEO returned an empty audit response.")

        val obj = JSONObject(rawJson)
        val bugsArr = obj.optJSONArray("bugsAndRisks")
        val growthArr = obj.optJSONArray("growthPlaybook")
        val bugs = buildList {
            if (bugsArr != null) {
                for (i in 0 until bugsArr.length()) {
                    val s = bugsArr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }
        val growth = buildList {
            if (growthArr != null) {
                for (i in 0 until growthArr.length()) {
                    val s = growthArr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }
        val refBonus = if (obj.has("recommendedReferralBonus") && !obj.isNull("recommendedReferralBonus")) {
            obj.optLong("recommendedReferralBonus").takeIf { it in 0L..100L }
        } else null
        val minDep = if (obj.has("recommendedMinDeposit") && !obj.isNull("recommendedMinDeposit")) {
            obj.optLong("recommendedMinDeposit").takeIf { it in 10L..500L }
        } else null

        return ExecutiveAuditReport(
            healthScore = obj.optInt("healthScore", 70).coerceIn(0, 100),
            growthStage = obj.optString("growthStage", "Building").ifBlank { "Building" },
            headline = obj.optString("headline", "Fire8 snapshot reviewed.").ifBlank { "Fire8 snapshot reviewed." },
            bugsAndRisks = bugs,
            growthPlaybook = growth,
            recommendedReferralBonus = refBonus,
            recommendedMinDeposit = minDep
        )
    }

    suspend fun designEmployee(goal: String, snapshotText: String): EmployeeDraft {
        val prompt = buildString {
            appendLine("Design one specialized AI employee to help run and grow Fire8.")
            appendLine("Admin's goal: $goal")
            appendLine()
            appendLine("Current Fire8 context:")
            appendLine(snapshotText)
        }
        val rawJson = runWithFallback(primaryEmployeeModel, fallbackEmployeeModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI CEO returned an empty employee design.")

        val obj = JSONObject(rawJson)
        return EmployeeDraft(
            name = obj.optString("name", "Fire8 Specialist AI").trim().take(60),
            roleTitle = obj.optString("roleTitle", "Operations Specialist").trim().take(80),
            specialty = AiEmployeeSpecialty.from(obj.optString("specialty")),
            instructions = obj.optString("instructions").trim().take(1500)
                .ifBlank { "Monitor Fire8 operations, flag bottlenecks, and suggest actionable fixes." }
        )
    }

    suspend fun streamChat(
        userMessage: String,
        history: List<Content>,
        snapshotText: String,
        onPartial: (String) -> Unit
    ): String {
        val enrichedPrompt = if (history.isEmpty()) {
            "LIVE FIRE8 DATA:\n$snapshotText\n\nADMIN QUESTION: $userMessage"
        } else {
            "(Refreshed live snapshot:\n$snapshotText)\n\nADMIN: $userMessage"
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = history)
            val sb = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartial(sb.toString())
                }
            }
            sb.toString()
        }
    }

    suspend fun streamEmployeeMission(
        employee: AiEmployee,
        snapshotText: String,
        onPartial: (String) -> Unit
    ): String {
        val prompt = buildString {
            appendLine("Act as AI Employee: ${employee.name} (${employee.roleTitle}).")
            appendLine("Specialty: ${employee.parsedSpecialty.label}")
            appendLine("Mission instructions: ${employee.instructions}")
            appendLine()
            appendLine("Deliver a crisp, structured report with:")
            appendLine("1. Key Finding (2 lines max)")
            appendLine("2. Top 3 Action Steps for Admin right now")
            appendLine("3. Expected Impact on growth, trust, or bug reduction")
            appendLine("Keep it tight, practical, and under 220 words.")
            appendLine()
            appendLine("LIVE FIRE8 SNAPSHOT:")
            appendLine(snapshotText)
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartial(sb.toString())
                }
            }
            sb.toString()
        }
    }
}
