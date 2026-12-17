package com.example.ai

import android.util.Log
import com.example.data.CourseJsonCodec
import com.example.data.CourseLevel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "PdfCourseGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
const val MAX_PDF_BYTES = 20 * 1024 * 1024 // 20 MB

private val HTTP_CODE_REGEX = Regex("\\b([45]\\d{2})\\b")
private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "timed out",
    "timeout",
    "sockettimeout",
    "connection reset",
    "jsondecodingexception",
    "expected end of the object",
    "had 'eof'"
)

data class CourseGenerationResult(
    val courseTitle: String,
    val levels: List<CourseLevel>
)

class CourseParseException(
    message: String,
    val finishReason: String?,
    val finishMessage: String?,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

private data class RawGenerationOutput(
    val text: String,
    val finishReason: String?,
    val finishMessage: String?,
    val modelName: String
)

class PdfCourseGenerator {
    private val courseSchema = Schema.obj(
        properties = mapOf(
            "courseTitle" to Schema.string(description = "A concise, engaging RPG course title derived from the PDF"),
            "levels" to Schema.array(
                description = "3 to 5 concise progressive RPG study levels covering the PDF material in order",
                items = Schema.obj(
                    properties = mapOf(
                        "levelNumber" to Schema.integer(description = "Sequential level number starting at 1"),
                        "title" to Schema.string(description = "Short quest-like title for this section"),
                        "difficulty" to Schema.enumeration(
                            values = listOf("Easy", "Medium", "Hard"),
                            description = "Difficulty tier of the material"
                        ),
                        "xpReward" to Schema.integer(description = "XP reward: 25 for Easy, 50 for Medium, 100 for Hard"),
                        "coinReward" to Schema.integer(description = "Coin reward: 10 for Easy, 20 for Medium, 40 for Hard"),
                        "studyGuide" to Schema.obj(
                            properties = mapOf(
                                "summary" to Schema.string(description = "1 to 2 short paragraphs summarizing this section"),
                                "keyPoints" to Schema.array(
                                    items = Schema.string(),
                                    description = "3 to 4 crisp, concise takeaway bullet points"
                                ),
                                "definitions" to Schema.array(
                                    items = Schema.obj(
                                        properties = mapOf(
                                            "term" to Schema.string(),
                                            "meaning" to Schema.string()
                                        )
                                    ),
                                    description = "3 concise key terms and definitions from this section"
                                )
                            )
                        ),
                        "visualBreakdowns" to Schema.array(
                            description = "1 to 3 visual analyses of graphs, charts, spectra, reaction schemes, chemical/molecular structures, diagrams, or tables visible on the PDF pages",
                            items = Schema.obj(
                                properties = mapOf(
                                    "title" to Schema.string(description = "Figure name or concise title of the graph, molecule, spectrum, reaction, or diagram"),
                                    "visualType" to Schema.enumeration(
                                        values = listOf("Graph", "Molecule", "Spectrum", "Reaction", "Diagram", "Table"),
                                        description = "Category of the visual element"
                                    ),
                                    "description" to Schema.string(description = "Concise visual reading: axes/curves/trends for graphs, bonds/geometry/orbitals for molecules, arrows/reagents for reactions, or columns/values for tables"),
                                    "keyTakeaway" to Schema.string(description = "1 crisp sentence summarizing what this visual proves or illustrates")
                                )
                            )
                        ),
                        "flashcards" to Schema.array(
                            description = "4 to 6 concise active-recall flashcards per level",
                            items = Schema.obj(
                                properties = mapOf(
                                    "front" to Schema.string(description = "Question, term, reaction, or visual prompt"),
                                    "back" to Schema.string(description = "Concise answer, mechanism, or key formula"),
                                    "tag" to Schema.enumeration(
                                        values = listOf("Concept", "Formula", "Visual"),
                                        description = "Flashcard focus tag"
                                    )
                                )
                            )
                        ),
                        "quiz" to Schema.array(
                            description = "3 multiple-choice mastery questions",
                            items = Schema.obj(
                                properties = mapOf(
                                    "question" to Schema.string(),
                                    "options" to Schema.array(
                                        items = Schema.string(),
                                        description = "Exactly 4 short answer choices"
                                    ),
                                    "correctIndex" to Schema.integer(description = "Zero-based index (0-3) of the correct option"),
                                    "explanation" to Schema.string(description = "1 short sentence explaining why the answer is correct")
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = courseSchema
        maxOutputTokens = 32768
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isStreamJsonEofFailure(e: Throwable): Boolean {
        val chainMessages = buildCauseChain(e)
            .joinToString(" | ") { "${it::class.simpleName}: ${it.message.orEmpty()}" }
            .lowercase()
        return "jsondecodingexception" in chainMessages ||
            "expected end of the object" in chainMessages ||
            "had 'eof'" in chainMessages
    }

    private fun isTransientAiFailure(e: Throwable): Boolean {
        val chainMessages = buildCauseChain(e)
            .joinToString(" | ") { "${it::class.simpleName}: ${it.message.orEmpty()}" }
            .lowercase()

        if ("app check" in chainMessages ||
            "attestation" in chainMessages ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainMessages)
        ) {
            return false
        }

        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ResponseStoppedException) {
            val finishReason = e.response.candidates.firstOrNull()?.finishReason?.name
            return finishReason == "MAX_TOKENS"
        }
        if (e is ServerException || e is UnknownException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainMessages) ||
                TRANSIENT_ERROR_PHRASES.any { phrase -> phrase in chainMessages }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String, Boolean) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, "gemini-4-hydrogen", false) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = formatDetailedAiError(e)
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary model failed with non-transient error: $detail", e)
                throw e
            }
            Log.w(TAG, "Primary model hit transient error ($detail); falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, "gemini-3.5-flash-lite", true) }
    }

    private suspend fun collectStreamOrUnary(
        model: GenerativeModel,
        modelName: String,
        allowUnaryOnStreamEof: Boolean,
        prompt: com.google.firebase.ai.type.Content,
        onStreamProgress: (Int) -> Unit
    ): RawGenerationOutput {
        try {
            val buffer = StringBuilder()
            var lastResponse: GenerateContentResponse? = null
            model.generateContentStream(prompt).collect { chunk ->
                lastResponse = chunk
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress(buffer.length)
                }
            }
            val candidate = lastResponse?.candidates?.firstOrNull()
            val finishReason = candidate?.finishReason?.name
            val finishMessage = candidate?.finishMessage
            Log.d(
                TAG,
                "Stream completed with model=$modelName (${buffer.length} chars, finishReason=$finishReason)"
            )
            return RawGenerationOutput(
                text = buffer.toString(),
                finishReason = finishReason,
                finishMessage = finishMessage,
                modelName = modelName
            )
        } catch (e: Exception) {
            if (allowUnaryOnStreamEof && isStreamJsonEofFailure(e)) {
                currentCoroutineContext().ensureActive()
                Log.w(
                    TAG,
                    "SSE stream hit JSON EOF on $modelName; retrying unary generateContent()",
                    e
                )
                val response = model.generateContent(prompt)
                val candidate = response.candidates.firstOrNull()
                val text = response.text.orEmpty()
                onStreamProgress(text.length)
                return RawGenerationOutput(
                    text = text,
                    finishReason = candidate?.finishReason?.name,
                    finishMessage = candidate?.finishMessage,
                    modelName = modelName
                )
            }
            throw e
        }
    }

    suspend fun generateCourseFromPdf(
        pdfBytes: ByteArray,
        fileName: String,
        onStreamProgress: (Int) -> Unit
    ): CourseGenerationResult {
        require(pdfBytes.isNotEmpty()) { "Selected PDF file is empty." }
        require(pdfBytes.size <= MAX_PDF_BYTES) { "PDF exceeds the 20 MB size limit." }

        val projectId = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull() ?: "unknown"
        Log.d(
            TAG,
            "Starting PDF course generation for '$fileName' (${pdfBytes.size} bytes), project=$projectId, ${AppCheckDiagnostics.summary()}"
        )

        val prompt = content {
            inlineData(pdfBytes, "application/pdf")
            text(
                """
                Inspect every page of the attached PDF ("$fileName") visually—including page images, graphs, charts, spectra, reaction schemes, chemical/molecular structures, diagrams, tables, and scanned notes.
                Organize the material into 3 to 5 concise progressive RPG study levels (group longer chapters into at most 5 levels so output stays compact and never truncates).
                Keep every field tight and high-signal:
                - studyGuide.summary: 1 to 2 short paragraphs.
                - studyGuide.keyPoints: 3 to 4 concise bullet points.
                - studyGuide.definitions: 3 key terms with brief meanings.
                - visualBreakdowns: 1 to 3 concise breakdowns of actual graphs, molecules, spectra, reactions, diagrams, or tables seen on the PDF pages (describing axes/curves, molecular bonds/geometry, or reaction steps + 1 keyTakeaway).
                - flashcards: 4 to 6 concise active-recall flashcards per level with front, back, and tag ("Concept", "Formula", or "Visual").
                - quiz: 3 multiple-choice questions, 4 short options each, correctIndex (0-3), and a 1-sentence explanation.
                - difficulty: Easy (25 XP / 10 Coins), Medium (50 XP / 20 Coins), or Hard (100 XP / 40 Coins).
                Return strictly raw JSON matching the configured responseSchema.
                """.trimIndent()
            )
        }

        val output = runWithFallback { model, modelName, isFallback ->
            Log.d(TAG, "Generating course with model=$modelName (fallback=$isFallback)")
            collectStreamOrUnary(
                model = model,
                modelName = modelName,
                allowUnaryOnStreamEof = isFallback,
                prompt = prompt,
                onStreamProgress = onStreamProgress
            )
        }

        if (output.text.isBlank()) {
            throw CourseParseException(
                message = "Model (${output.modelName}) returned empty output (finishReason=${output.finishReason ?: "UNKNOWN"}).",
                finishReason = output.finishReason,
                finishMessage = output.finishMessage
            )
        }

        return try {
            val (courseTitle, levels) = CourseJsonCodec.parseCoursePayload(output.text)
            if (levels.isEmpty()) {
                throw CourseParseException(
                    message = "No study levels extracted (finishReason=${output.finishReason ?: "UNKNOWN"}).",
                    finishReason = output.finishReason,
                    finishMessage = output.finishMessage
                )
            }
            CourseGenerationResult(courseTitle = courseTitle, levels = levels)
        } catch (e: CourseParseException) {
            throw e
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Failed to parse JSON from ${output.modelName} (finishReason=${output.finishReason}, finishMessage=${output.finishMessage}, chars=${output.text.length})",
                e
            )
            throw CourseParseException(
                message = "Failed to parse structured JSON from ${output.modelName} (finishReason=${output.finishReason ?: "UNKNOWN"}): ${e.message}",
                finishReason = output.finishReason,
                finishMessage = output.finishMessage,
                cause = e
            )
        }
    }

    companion object {
        private fun buildCauseChain(throwable: Throwable): List<Throwable> {
            val chain = mutableListOf<Throwable>()
            val visited = mutableSetOf<Throwable>()
            var current: Throwable? = throwable
            while (current != null && visited.add(current) && chain.size < 8) {
                chain.add(current)
                current = current.cause
            }
            return chain
        }

        fun formatDetailedAiError(e: Throwable): String {
            val chain = buildCauseChain(e)
            val rootType = e::class.simpleName ?: "Exception"
            val parts = mutableListOf<String>()

            val allMessages = chain.mapNotNull { t ->
                val name = t::class.simpleName ?: "Throwable"
                val msg = t.message?.trim().orEmpty()
                if (msg.isNotEmpty()) "[$name] $msg" else "[$name]"
            }

            val combinedText = allMessages.joinToString(" -> ")
            val httpMatch = HTTP_CODE_REGEX.find(combinedText)
            if (httpMatch != null) {
                parts.add("HTTP ${httpMatch.groupValues[1]}")
            }

            when (e) {
                is ResponseStoppedException -> {
                    val candidate = e.response.candidates.firstOrNull()
                    val reason = candidate?.finishReason?.name ?: "UNKNOWN"
                    parts.add("FinishReason: $reason")
                    candidate?.finishMessage?.takeIf { it.isNotBlank() }?.let {
                        parts.add("FinishMsg: $it")
                    }
                }

                is CourseParseException -> {
                    parts.add("FinishReason: ${e.finishReason ?: "UNKNOWN"}")
                    e.finishMessage?.takeIf { it.isNotBlank() }?.let {
                        parts.add("FinishMsg: $it")
                    }
                }
            }

            if (e is FirebaseAIException) {
                parts.add("Type: $rootType")
            }

            val header = if (parts.isNotEmpty()) parts.joinToString(" | ") else rootType
            return "$header\n$combinedText\n${AppCheckDiagnostics.summary()}"
        }
    }
}
