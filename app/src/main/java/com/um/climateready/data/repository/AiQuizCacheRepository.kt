package com.um.climateready.data.repository

import android.content.Context
import com.google.gson.Gson
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.core.util.AiApiPreferences
import com.um.climateready.core.util.SafeLog
import com.um.climateready.feature.quiz.AiQuestionClient
import com.um.climateready.feature.quiz.QuizQuestionProvider
import com.um.climateready.feature.quiz.QuizUiQuestion
import com.um.climateready.feature.quiz.ScenarioQuizViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

data class CachedAiQuizBatch(
    val generatedAtMillis: Long,
    val hazardCategory: String,
    val weatherSnapshot: String,
    val questions: List<QuizUiQuestion>
)

data class AiBatchFetchResult(
    val questions: List<QuizUiQuestion>,
    val hazardCategory: String,
    val weatherSnapshot: String,
    val fromCache: Boolean,
    val generatedNow: Boolean,
    val failureReason: String? = null
)

/**
 * Enforces a 1-hour AI generation cooldown across app launches and quiz starts:
 * - On app open, automatically generates 3 live AI questions matching the current live hazard focus
 *   and starts a 1-hour cooldown.
 * - Any AI quiz started within that 1-hour window reuses the cached 3 AI questions for this hour
 *   so Gemini is called at most once per hour.
 */
object AiQuizCacheRepository {

    const val COOLDOWN_MILLIS: Long = 60L * 60L * 1000L
    private const val PREFS_NAME = "ai_quiz_cooldown_prefs"
    private const val KEY_CACHED_BATCH = "cached_ai_batch"

    private val gson = Gson()
    private val isGenerating = AtomicBoolean(false)

    @Volatile
    private var memoryCachedBatch: CachedAiQuizBatch? = null

    @Volatile
    private var isMemoryCacheLoaded: Boolean = false

    fun isCurrentlyGenerating(): Boolean = isGenerating.get()

    fun remainingCooldownMillis(
        lastGeneratedMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        cooldownMillis: Long = COOLDOWN_MILLIS
    ): Long {
        if (lastGeneratedMillis <= 0L) return 0L
        val elapsed = nowMillis - lastGeneratedMillis
        if (elapsed < 0L) return 0L
        return (cooldownMillis - elapsed).coerceAtLeast(0L)
    }

    fun isCooldownActive(
        lastGeneratedMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        cooldownMillis: Long = COOLDOWN_MILLIS
    ): Boolean = remainingCooldownMillis(lastGeneratedMillis, nowMillis, cooldownMillis) > 0L

    fun formatCooldownRemaining(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Ready"
        val totalSeconds = (remainingMillis + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "${minutes}m ${seconds.toString().padStart(2, '0')}s"
    }

    fun preloadCache(context: Context) {
        if (!isMemoryCacheLoaded) {
            loadBatchFromDisk(context)
        }
    }

    fun getCachedBatch(context: Context): CachedAiQuizBatch? {
        if (isMemoryCacheLoaded) {
            return memoryCachedBatch
        }
        return loadBatchFromDisk(context)
    }

    @Synchronized
    private fun loadBatchFromDisk(context: Context): CachedAiQuizBatch? {
        if (isMemoryCacheLoaded) return memoryCachedBatch
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHED_BATCH, null)
        val parsed = if (raw == null) {
            null
        } else {
            try {
                gson.fromJson(raw, CachedAiQuizBatch::class.java)
            } catch (e: Exception) {
                SafeLog.w("AiQuizCacheRepo", "Failed to parse cached AI batch JSON", e)
                null
            }
        }
        memoryCachedBatch = parsed
        isMemoryCacheLoaded = true
        return parsed
    }

    fun getRemainingCooldownMillis(context: Context, nowMillis: Long = System.currentTimeMillis()): Long {
        val cached = getCachedBatch(context) ?: return 0L
        if (cached.questions.size < ScenarioQuizViewModel.AI_GENERATED_COUNT) return 0L
        return remainingCooldownMillis(cached.generatedAtMillis, nowMillis)
    }

    suspend fun prefetchOnAppOpen(context: Context) {
        val appContext = context.applicationContext
        val cached = getCachedBatch(appContext)
        if (cached != null &&
            cached.questions.size == ScenarioQuizViewModel.AI_GENERATED_COUNT &&
            isCooldownActive(cached.generatedAtMillis)
        ) {
            return
        }
        withContext(Dispatchers.IO) {
            runCatching { getOrGenerateAiThree(appContext) }
        }
    }

    suspend fun getOrGenerateAiThree(context: Context): AiBatchFetchResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext

        getCachedBatch(appContext)?.let { cached ->
            if (cached.questions.size == ScenarioQuizViewModel.AI_GENERATED_COUNT &&
                isCooldownActive(cached.generatedAtMillis)
            ) {
                return@withContext AiBatchFetchResult(
                    questions = cached.questions,
                    hazardCategory = cached.hazardCategory,
                    weatherSnapshot = cached.weatherSnapshot,
                    fromCache = true,
                    generatedNow = false
                )
            }
        }

        if (!isGenerating.compareAndSet(false, true)) {
            // Wait briefly for an in-flight startup prefetch to finish populating the cache.
            repeat(45) {
                delay(200)
                getCachedBatch(appContext)?.let { cached ->
                    if (cached.questions.size == ScenarioQuizViewModel.AI_GENERATED_COUNT &&
                        isCooldownActive(cached.generatedAtMillis)
                    ) {
                        return@withContext AiBatchFetchResult(
                            questions = cached.questions,
                            hazardCategory = cached.hazardCategory,
                            weatherSnapshot = cached.weatherSnapshot,
                            fromCache = true,
                            generatedNow = false
                        )
                    }
                }
                if (!isGenerating.get()) return@repeat
            }

            if (!isGenerating.compareAndSet(false, true)) {
                val env = EnvironmentRepository(appContext).fetchEnvironmentalStatus()
                val bank = AssetDataManager.getInstance(appContext).scenarioQuestions
                val (seeds, _) = ScenarioQuizViewModel.selectAiQuizBankSplit(bank, env.dominantHazardCategory)
                return@withContext AiBatchFetchResult(
                    questions = seeds.map { ScenarioQuizViewModel.toUiQuestion(it, isAiGenerated = false) },
                    hazardCategory = env.dominantHazardCategory,
                    weatherSnapshot = "${env.weatherIcon} ${env.weatherCondition} • ${env.readingValue}",
                    fromCache = false,
                    generatedNow = false,
                    failureReason = "AI generation still in progress"
                )
            }
        }

        try {
            // Re-check cache after acquiring the generation lock.
            getCachedBatch(appContext)?.let { cached ->
                if (cached.questions.size == ScenarioQuizViewModel.AI_GENERATED_COUNT &&
                    isCooldownActive(cached.generatedAtMillis)
                ) {
                    return@withContext AiBatchFetchResult(
                        questions = cached.questions,
                        hazardCategory = cached.hazardCategory,
                        weatherSnapshot = cached.weatherSnapshot,
                        fromCache = true,
                        generatedNow = false
                    )
                }
            }

            val envRepo = EnvironmentRepository(appContext)
            val env = runCatching { envRepo.fetchLiveFromNetwork() }
                .getOrElse { envRepo.fetchEnvironmentalStatus() }
            val liveHazard = env.dominantHazardCategory
            val weatherSnapshot = "${env.weatherIcon} ${env.weatherCondition} • ${env.readingValue}"

            val bank = AssetDataManager.getInstance(appContext).scenarioQuestions
            val (aiSeeds, _) = ScenarioQuizViewModel.selectAiQuizBankSplit(
                bank = bank,
                dominantHazard = liveHazard
            )

            if (aiSeeds.isEmpty()) {
                return@withContext AiBatchFetchResult(
                    questions = emptyList(),
                    hazardCategory = liveHazard,
                    weatherSnapshot = weatherSnapshot,
                    fromCache = false,
                    generatedNow = false,
                    failureReason = "Offline bank unavailable"
                )
            }

            val effectiveKey = AiApiPreferences.getEffectiveApiKey(appContext)
            val aiClient = AiQuestionClient(effectiveKey)
            val questionProvider = QuizQuestionProvider { scenario ->
                aiClient.generateQuestion(scenario, AiApiPreferences.DEFAULT_MODEL)
            }

            val generatedQuestions = coroutineScope {
                aiSeeds.map { seed ->
                    async(Dispatchers.IO) {
                        val fallback = ScenarioQuizViewModel.toUiQuestion(seed, isAiGenerated = false)
                        val prompt =
                            "Current UM / Petaling Jaya live weather: ${env.weatherCondition}, ${env.readingValue}. " +
                                "12h prediction: ${env.forecastSummary}. " +
                                "STRICTLY use category=\"${seed.category}\" and a matching relatedLearningUnitId. " +
                                "Reference campus scenario: ${seed.scenario}"

                        val generated = questionProvider.getQuestion(
                            scenario = prompt,
                            fallback = fallback
                        )
                        if (generated.category == seed.category) {
                            generated.copy(
                                questionType = seed.questionType,
                                imageAsset = "",
                                isAiGenerated = (generated.question != fallback.question)
                            )
                        } else {
                            fallback
                        }
                    }
                }.awaitAll()
            }

            val liveAiCount = generatedQuestions.count { it.isAiGenerated }
            if (liveAiCount > 0) {
                saveCachedBatch(
                    appContext,
                    CachedAiQuizBatch(
                        generatedAtMillis = System.currentTimeMillis(),
                        hazardCategory = liveHazard,
                        weatherSnapshot = weatherSnapshot,
                        questions = generatedQuestions
                    )
                )
            }

            AiBatchFetchResult(
                questions = generatedQuestions,
                hazardCategory = liveHazard,
                weatherSnapshot = weatherSnapshot,
                fromCache = false,
                generatedNow = liveAiCount > 0,
                failureReason = if (liveAiCount == 0) aiClient.lastError ?: "Offline fallback" else null
            )
        } finally {
            isGenerating.set(false)
        }
    }

    private fun saveCachedBatch(context: Context, batch: CachedAiQuizBatch) {
        memoryCachedBatch = batch
        isMemoryCacheLoaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CACHED_BATCH, gson.toJson(batch)).apply()
    }
}
