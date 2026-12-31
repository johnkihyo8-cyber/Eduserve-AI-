package com.example.data.remote

import android.util.Log
import com.example.core.AppLanguage
import com.example.data.ContentSubmission
import com.example.data.LibraryItem
import com.example.data.TopicGap
import com.example.data.TutorMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "EduServeAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class GeneratedDraftResult(
    val title: String,
    val description: String,
    val bodyContent: String,
    val sourceAttribution: String
)

data class EntranceDoorReviewResult(
    val summary: String,
    val copyrightStatus: String,
    val curriculumFit: String,
    val recommendedAction: String
)

class EduServeAiService {
    private val tutorSystemInstruction = content {
        text(
            "You are EDUSERVE AI Tutor, an accurate, patient, bilingual (Kiswahili and English) tutor " +
                "for Tanzanian secondary school students (Form 1–6). " +
                "Adapt explanations to the student's class level, give step-by-step teaching, concrete examples, " +
                "define hard terms simply, end with 2 quick practice questions, and never invent facts. " +
                "If unsure, explicitly state your uncertainty. When verified EduServe Library context is provided, " +
                "ground your answer in it first. Clearly label when a topic lacks verified library notes."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTutorModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackTutorModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val draftSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise lesson title"),
            "description" to Schema.string(description = "Short 1-2 sentence overview"),
            "bodyContent" to Schema.string(description = "Full structured lesson notes, key terms, examples, summary, and 3 practice questions with answers"),
            "sourceAttribution" to Schema.string(description = "Curriculum basis and copyright-safe note stating original educational synthesis")
        )
    )

    private val reviewSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Overall accuracy, clarity, and language quality assessment"),
            "copyrightStatus" to Schema.string(description = "Copyright and safety review note"),
            "curriculumFit" to Schema.string(description = "Tanzania secondary curriculum alignment note"),
            "recommendedAction" to Schema.enumeration(listOf("APPROVE", "REQUEST_CHANGES", "HOLD", "REJECT"))
        )
    )

    private fun createSchemaModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryDraftModel by lazy { createSchemaModel("gemini-4-hydrogen", ThinkingLevel.LOW, draftSchema) }
    private val fallbackDraftModel by lazy { createSchemaModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, draftSchema) }
    private val primaryReviewModel by lazy { createSchemaModel("gemini-4-hydrogen", ThinkingLevel.LOW, reviewSchema) }
    private val fallbackReviewModel by lazy { createSchemaModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, reviewSchema) }

    private fun isTransientFailure(e: Exception): Boolean {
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
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamTutorReply(
        question: String,
        formLevel: String,
        language: AppLanguage,
        history: List<TutorMessage>,
        matchedLibraryItems: List<LibraryItem>,
        onChunk: (String) -> Unit
    ): String {
        val libraryContext = if (matchedLibraryItems.isNotEmpty()) {
            matchedLibraryItems.take(2).joinToString("\n\n---\n\n") {
                "VERIFIED EDUSERVE NOTE: ${it.title} (${it.subject}, ${it.formLevel})\n${it.bodyContent.take(1500)}"
            }
        } else {
            "NO MATCHING VERIFIED EDUSERVE LIBRARY ITEM FOUND FOR THIS TOPIC."
        }

        val chatHistory = history.takeLast(8).map { msg ->
            content(if (msg.sender == "USER") "user" else "model") { text(msg.text) }
        }

        val prompt = buildString {
            appendLine("Student Level: $formLevel")
            appendLine("Preferred Language: ${language.label} (respond naturally in this language unless the student writes in the other language).")
            appendLine("Library Grounding:")
            appendLine(libraryContext)
            appendLine()
            appendLine("Student Question: $question")
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
    }

    suspend fun generateAiSpecialDraft(
        subject: String,
        topic: String,
        formLevel: String,
        language: AppLanguage,
        contentType: String
    ): GeneratedDraftResult {
        val prompt = """
            Create an original, curriculum-aligned Tanzanian secondary school educational resource for $formLevel.
            Subject: $subject
            Topic: $topic
            Type: $contentType
            Language: ${language.label}
            Include: clear learning objectives, step-by-step explanation, key vocabulary, local Tanzanian examples where relevant, a concise summary, and 3 practice questions with explained answers.
            Do NOT copy copyrighted textbook text; synthesize original accurate notes and note the curriculum alignment.
        """.trimIndent()

        val rawJson = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(rawJson)
        return GeneratedDraftResult(
            title = json.getString("title"),
            description = json.getString("description"),
            bodyContent = json.getString("bodyContent"),
            sourceAttribution = json.getString("sourceAttribution")
        )
    }

    suspend fun reviewSubmissionForEntranceDoor(submission: ContentSubmission): EntranceDoorReviewResult {
        val prompt = """
            Review this educational content submission for EDUSERVE AI Entrance Door before students see it.
            Title: ${submission.title}
            Subject: ${submission.subject} (${submission.formLevel})
            Language: ${submission.language}
            Origin: ${submission.origin}
            Copyright Confirmed by Author: ${submission.copyrightConfirmed}
            Source Attribution: ${submission.sourceAttribution}
            Content:
            ${submission.bodyContent.take(3500)}

            Evaluate: factual accuracy, curriculum alignment, language clarity, student safety, and copyright risk.
        """.trimIndent()

        val rawJson = runWithFallback(primaryReviewModel, fallbackReviewModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(rawJson)
        return EntranceDoorReviewResult(
            summary = json.getString("summary"),
            copyrightStatus = json.getString("copyrightStatus"),
            curriculumFit = json.getString("curriculumFit"),
            recommendedAction = json.optString("recommendedAction", "HOLD")
        )
    }

    suspend fun generateLearningPath(
        formLevel: String,
        language: AppLanguage,
        completedTitles: List<String>,
        weakTopics: List<String>,
        availableSubjects: List<String>,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Create a focused 5-step personalized weekly study plan for a Tanzanian $formLevel student in ${language.label}.
            Already completed lessons: ${completedTitles.joinToString().ifBlank { "None yet" }}
            Weak exam topics needing revision: ${weakTopics.joinToString().ifBlank { "None recorded yet" }}
            Available subjects: ${availableSubjects.joinToString()}
            Keep it encouraging, structured, actionable, and concise.
        """.trimIndent()

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
    }

    suspend fun generateUchambuziReport(
        gaps: List<TopicGap>,
        feedbackSummaries: List<String>,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val gapLines = gaps.take(15).joinToString("\n") {
            "- ${it.subject}: ${it.topic} (${it.formLevel}, ${it.language}) — ${it.requestCount} requests [${it.urgency}, ${it.status}]"
        }
        val prompt = """
            You are AI Uchambuzi (Student Needs Detection System) for EDUSERVE AI Owner.
            Respond in ${language.label}.
            Top Missing Topic Gaps:
            ${gapLines.ifBlank { "No topic gaps recorded yet." }}

            Recent Feedback Themes:
            ${feedbackSummaries.take(10).joinToString("\n").ifBlank { "No feedback submitted yet." }}

            Provide: (1) Top 3 priority content gaps to send to AI Special, (2) Recurring learner challenges, (3) Suggested action plan. Do NOT include personal student identifiers. Do NOT assign PREMIUM status automatically.
        """.trimIndent()

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
    }

    suspend fun generateInnovationPlan(
        ownerInstruction: String,
        currentVersion: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            You are the EDUSERVE AI Innovation & Improvement Lab Architect.
            Current App Version: $currentVersion
            Owner Improvement Instruction: "$ownerInstruction"

            Produce a controlled engineering plan:
            1. Scope & Existing System Impact
            2. Compatibility & Privacy/Security Checks
            3. Phased Implementation Checklist
            4. Verification & Test Plan
            5. Rollback Strategy before Global Release
            Clearly note that nothing is applied to production without Owner approval and testing.
        """.trimIndent()

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
    }
}
