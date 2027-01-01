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

data class CustomRoomDraft(
    val title: String,
    val mode: String, // FULL_MAP or CLASH_SQUAD
    val mapName: String,
    val teamType: String, // SOLO, DUO, SQUAD, 1v1, 2v2, 3v3, 4v4
    val entryFee: Long,
    val perKillReward: Long,
    val commissionPercent: Long,
    val winningPrize: Long,
    val maxSlots: Long,
    val scheduledTimeText: String,
    val rulesSummary: String
)

class AiCeoService {

    companion object {
        fun isAppCheckError(error: Throwable?): Boolean {
            var current = error
            var depth = 0
            while (current != null && depth < 6) {
                val cls = current::class.java.simpleName.lowercase()
                val msg = current.message.orEmpty().lowercase()
                if ("appcheck" in cls ||
                    "app check" in msg ||
                    "appcheck" in msg ||
                    "attestation" in msg ||
                    "placeholder" in msg ||
                    ("invalid" in msg && "token" in msg) ||
                    ("enforced" in msg && "token" in msg) ||
                    ("403" in msg && ("token" in msg || "firebase" in msg || "permission" in msg || "unauthenticated" in msg)) ||
                    ("unauthenticated" in msg && "firebase" in msg)
                ) {
                    return true
                }
                current = current.cause
                depth += 1
            }
            return false
        }

        fun formatError(error: Throwable?): String {
            if (error == null) return "Unknown error"
            val cls = error::class.java.simpleName
            val msg = error.message?.trim().orEmpty().ifBlank { error.localizedMessage?.trim().orEmpty() }
                .ifBlank { "No message returned" }
            val cause = error.cause?.message?.trim()?.takeIf { it.isNotBlank() && it != msg }
            return if (cause != null) "$cls: $msg (Cause: $cause)" else "$cls: $msg"
        }
    }

    private val systemPrompt = content {
        text(
            "You are the AI CEO of Fire8, an esports Free Fire tournament app (Full Map & Clash Squad) " +
                "operating in Nepal with eSewa deposits/withdrawals, Bank QR deposits, referral bonuses, " +
                "proof verification, Custom Room Staff AI (ROOM_MANAGER), AI team payroll, and Admin/Staff moderation. " +
                "Give sharp, practical, concise, data-driven advice based ONLY on the real Fire8 live snapshot provided. " +
                "Never invent fake metrics or claim you silently modified server code; instead provide exact bug diagnoses, " +
                "config recommendations, profit/loss insights, custom room plans, and actionable playbooks the Admin can apply immediately. " +
                "When asked to respond in Nepali, speak natural, warm, respectful everyday Nepali (Devanagari script) " +
                "like a real trusted co-founder/CEO in Nepal."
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

    private val roomDraftSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Exciting short Free Fire custom room title, max 45 chars"),
            "mode" to Schema.enumeration(values = listOf("FULL_MAP", "CLASH_SQUAD")),
            "mapName" to Schema.enumeration(values = listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra")),
            "teamType" to Schema.string(description = "SOLO/DUO/SQUAD for FULL_MAP or 1v1/2v2/3v3/4v4 for CLASH_SQUAD"),
            "entryFee" to Schema.integer(description = "Entry fee in INR/NPR between 10 and 500"),
            "perKillReward" to Schema.integer(description = "Per-kill reward (0 for CLASH_SQUAD)"),
            "commissionPercent" to Schema.integer(description = "Platform commission percent (10-30)"),
            "winningPrize" to Schema.integer(description = "Booyah or winner prize pool"),
            "maxSlots" to Schema.integer(description = "48/24/12 for FULL_MAP or 2 for CLASH_SQUAD"),
            "scheduledTimeText" to Schema.string(description = "Suggested peak time, e.g. Today 8:00 PM NPT"),
            "rulesSummary" to Schema.string(description = "Short clear custom room rules (1-2 lines)")
        )
    )

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryAuditModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, auditSchema) }
    private val fallbackAuditModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, auditSchema) }

    private val primaryEmployeeModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, employeeSchema) }
    private val fallbackEmployeeModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, employeeSchema) }

    private val primaryRoomModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, roomDraftSchema) }
    private val fallbackRoomModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, roomDraftSchema) }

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
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary model failed with non-transient error", e)
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun runExecutiveAudit(snapshotText: String, preferNepali: Boolean = true): ExecutiveAuditReport {
        val langHint = if (preferNepali) {
            "Write headline, growthStage, bugsAndRisks, and growthPlaybook in natural Nepali (Devanagari script)."
        } else {
            "Write all fields in concise English."
        }
        val prompt = buildString {
            appendLine("Analyze this live Fire8 esports app snapshot and return a sharp executive audit.")
            appendLine("Prioritize concrete bug/bottleneck fixes, daily profit/loss health, and practical growth moves.")
            appendLine(langHint)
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

    suspend fun pingCheck(): String {
        val reply = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream("Reply with just: OK").collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString().trim()
        }
        if (reply.isBlank()) throw IllegalStateException("AI returned an empty reply.")
        return reply.take(40)
    }

    suspend fun draftCustomRoom(goal: String, preferredMode: String, snapshotText: String): CustomRoomDraft {
        val prompt = buildString {
            appendLine("Design one profitable, player-friendly Free Fire custom room for Fire8 Nepal.")
            appendLine("Preferred mode: $preferredMode")
            appendLine("Admin note: ${goal.ifBlank { "Peak-time popular room" }}")
            appendLine()
            appendLine("LIVE FIRE8 DATA:")
            appendLine(snapshotText)
        }
        val rawJson = runWithFallback(primaryRoomModel, fallbackRoomModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty custom room draft.")
        val obj = JSONObject(rawJson)
        val mode = if (obj.optString("mode").equals("CLASH_SQUAD", ignoreCase = true)) "CLASH_SQUAD" else "FULL_MAP"
        val mapName = obj.optString("mapName", "Bermuda").ifBlank { "Bermuda" }
        val teamType = obj.optString("teamType", if (mode == "CLASH_SQUAD") "1v1" else "SOLO").ifBlank {
            if (mode == "CLASH_SQUAD") "1v1" else "SOLO"
        }
        val entryFee = obj.optLong("entryFee", 30L).coerceIn(10L, 500L)
        val maxSlots = obj.optLong("maxSlots", if (mode == "CLASH_SQUAD") 2L else 48L).coerceIn(2L, 48L)
        val comm = obj.optLong("commissionPercent", 20L).coerceIn(10L, 35L)
        val pool = entryFee * maxSlots * (100L - comm) / 100L
        val perKill = if (mode == "CLASH_SQUAD") 0L else obj.optLong("perKillReward", 10L).coerceIn(0L, entryFee)
        val winPrize = obj.optLong("winningPrize", pool).coerceIn(entryFee, (pool * 2).coerceAtLeast(entryFee))
        return CustomRoomDraft(
            title = obj.optString("title", "Fire8 Peak $mapName Room").trim().take(50),
            mode = mode,
            mapName = mapName,
            teamType = teamType,
            entryFee = entryFee,
            perKillReward = perKill,
            commissionPercent = comm,
            winningPrize = winPrize,
            maxSlots = maxSlots,
            scheduledTimeText = obj.optString("scheduledTimeText", "Today 8:00 PM NPT").trim().take(40),
            rulesSummary = obj.optString("rulesSummary", "Mobile only. No hacks/teaming. Join with registered IGN & UID.").trim().take(240)
        )
    }

    suspend fun streamChat(
        userMessage: String,
        history: List<Content>,
        snapshotText: String,
        preferNepali: Boolean = true,
        onPartial: (String) -> Unit
    ): String {
        val langRule = if (preferNepali) {
            "IMPORTANT: Reply in warm, natural Nepali (Devanagari script) like talking to the Fire8 founder in Nepal."
        } else {
            "Reply concisely in English."
        }
        val enrichedPrompt = if (history.isEmpty()) {
            "$langRule\n\nLIVE FIRE8 DATA:\n$snapshotText\n\nADMIN QUESTION: $userMessage"
        } else {
            "$langRule\n(Refreshed live snapshot:\n$snapshotText)\n\nADMIN: $userMessage"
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

    suspend fun streamDailyBriefing(
        snapshotText: String,
        preferNepali: Boolean = true,
        onPartial: (String) -> Unit
    ): String {
        val prompt = if (preferNepali) {
            buildString {
                appendLine("तपाईं Fire8 एपको AI CEO हुनुहुन्छ। आजको दैनिक ब्रिफिङ नेपालीमा (देवनागरी लिपिमा) छोटो, स्पष्ट र फोन कलमा बोलेजस्तै प्राकृतिक तरिकाले दिनुहोस्।")
                appendLine("मार्कडाउन (*, #, -) प्रयोग नगर्नुहोस्। सिधै बोल्न मिल्ने ४ छोटो अनुच्छेदमा भन्नुहोस्:")
                appendLine("१. आजको नाफा वा घाटा (हिजोसँग तुलना र AI तलब खर्च कटाएपछि अवस्था)।")
                appendLine("२. आजको मुख्य चुनौती वा समस्या (जस्तै पेन्डिङ डिपोजिट, विथड्रअल, प्रुफ विवाद, वा कोठा समस्या)।")
                appendLine("३. एप बढाउन अब के थप्ने वा सुधार गर्ने (२ व्यावहारिक सुझाव)।")
                appendLine("४. अन्त्यमा सानो हौसला दिँदै 'अरू केही सोध्नुहुन्छ?' भन्नुहोस्।")
                appendLine()
                appendLine("आजको वास्तविक Fire8 डेटा:")
                appendLine(snapshotText)
            }
        } else {
            buildString {
                appendLine("You are the Fire8 AI CEO calling the founder with today's daily briefing.")
                appendLine("Speak naturally with NO markdown symbols (*, #, -). Cover in 4 short spoken paragraphs:")
                appendLine("1. Today's profit or loss (compared to yesterday and after AI team payroll).")
                appendLine("2. Top challenge or risk today (pending wallet, proof conflicts, or open issues).")
                appendLine("3. What to add or change next for growth (2 concrete actions).")
                appendLine("4. End by asking what the founder would like to discuss.")
                appendLine()
                appendLine("REAL FIRE8 DATA:")
                appendLine(snapshotText)
            }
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

    suspend fun streamVoiceTurn(
        userMessage: String,
        history: List<Content>,
        snapshotText: String,
        preferNepali: Boolean = true,
        onPartial: (String) -> Unit
    ): String {
        val styleRule = if (preferNepali) {
            "तपाईं Fire8 एपको AI CEO हुनुहुन्छ र अहिले फोन कलमा सिधै बोल्दै हुनुहुन्छ। " +
                "प्राकृतिक नेपालीमा (देवनागरीमा) २ देखि ४ छोटो वाक्यमा उत्तर दिनुहोस्। मार्कडाउन, बुलेट वा स्टारचिन्ह प्रयोग नगर्नुहोस्।"
        } else {
            "You are the Fire8 AI CEO on a live phone call with the founder. " +
                "Reply naturally in 2 to 4 short spoken sentences with zero markdown or bullet symbols."
        }
        val prompt = "$styleRule\n\nLIVE FIRE8 DATA:\n$snapshotText\n\nFOUNDER SAID: $userMessage"
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = history)
            val sb = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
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
        preferNepali: Boolean = true,
        onPartial: (String) -> Unit
    ): String {
        val langNote = if (preferNepali) {
            "Respond clearly in natural Nepali (Devanagari script)."
        } else {
            "Respond clearly in English."
        }
        val prompt = buildString {
            appendLine("Act as AI Employee: ${employee.name} (${employee.roleTitle}).")
            appendLine("Specialty: ${employee.parsedSpecialty.label}")
            appendLine("Monthly Salary: ₹${employee.monthlySalary}/mo")
            appendLine("Mission instructions: ${employee.instructions}")
            appendLine(langNote)
            appendLine()
            appendLine("Deliver a crisp, structured report with:")
            appendLine("1. Key Finding (2 lines max)")
            appendLine("2. Top 3 Action Steps for Admin right now")
            appendLine("3. Expected Impact on profit, growth, trust, or bug reduction")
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
