package com.um.climateready.feature.quiz

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.model.ScenarioQuestion
import com.um.climateready.data.repository.AiBatchFetchResult
import com.um.climateready.data.repository.AiQuizCacheRepository
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.QuizHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class AiCooldownUiState {
    data object Generating : AiCooldownUiState()
    data class Active(val themeLabel: String, val countdownText: String) : AiCooldownUiState()
    data object Ready : AiCooldownUiState()
}

data class PreparedAiQuizSession(
    val aiResult: AiBatchFetchResult,
    val focusCategory: String,
    val mergedQuestions: List<QuizUiQuestion>
)

class QuizHubViewModel(application: Application) : AndroidViewModel(application) {

    private val environmentRepository = EnvironmentRepository(application)
    private val quizHistoryRepository = QuizHistoryRepository(application)
    private val dataManager = AssetDataManager.getInstance(application)

    private val _envStatus = MutableLiveData<EnvironmentalStatus>()
    val envStatus: LiveData<EnvironmentalStatus> = _envStatus

    private val _historyCount = MutableLiveData(0)
    val historyCount: LiveData<Int> = _historyCount

    var selectedPracticeQuantity: Int = 5

    init {
        _envStatus.value = environmentRepository.fetchEnvironmentalStatus()
        refreshHistoryCount()
        viewModelScope.launch(Dispatchers.IO) {
            AiQuizCacheRepository.preloadCache(getApplication())
        }
    }

    fun getQuestionBank(): List<ScenarioQuestion> = dataManager.scenarioQuestions

    fun refreshHistoryCount() {
        _historyCount.value = quizHistoryRepository.getHistory().size
    }

    fun refreshLiveWeather(onComplete: ((EnvironmentalStatus) -> Unit)? = null) {
        viewModelScope.launch {
            val live = withContext(Dispatchers.IO) {
                environmentRepository.fetchLiveFromNetwork()
            }
            _envStatus.value = live
            onComplete?.invoke(live)
        }
    }

    /**
     * Fast O(1) main-thread-safe cooldown state read backed by [AiQuizCacheRepository]'s memory cache.
     */
    fun getCooldownUiState(): AiCooldownUiState {
        val app = getApplication<Application>()
        val cached = AiQuizCacheRepository.getCachedBatch(app)
        val remainingMs = AiQuizCacheRepository.getRemainingCooldownMillis(app)
        return when {
            AiQuizCacheRepository.isCurrentlyGenerating() && remainingMs <= 0L -> AiCooldownUiState.Generating
            remainingMs > 0L && cached != null -> AiCooldownUiState.Active(
                themeLabel = if (cached.hazardCategory == EnvironmentRepository.CATEGORY_ALL) {
                    "All Themes"
                } else {
                    EnvironmentRepository.hazardDisplayName(cached.hazardCategory)
                },
                countdownText = AiQuizCacheRepository.formatCooldownRemaining(remainingMs)
            )
            else -> AiCooldownUiState.Ready
        }
    }

    fun isCooldownActive(): Boolean =
        AiQuizCacheRepository.getRemainingCooldownMillis(getApplication()) > 0L

    fun getFormattedRemainingCooldown(): String =
        AiQuizCacheRepository.formatCooldownRemaining(
            AiQuizCacheRepository.getRemainingCooldownMillis(getApplication())
        )

    suspend fun prepareAiQuizSession(): PreparedAiQuizSession {
        val bank = getQuestionBank()
        val usedSnapshot = QuizSessionStore.usedAiQuizBankIds.toSet()
        val aiResult = AiQuizCacheRepository.getOrGenerateAiThree(getApplication())
        val focusCategory = aiResult.hazardCategory

        val freshBank = withContext(Dispatchers.Default) {
            ScenarioQuizViewModel.selectFreshBankQuestions(
                bank = bank,
                focusCategory = focusCategory,
                recentlyUsedIds = usedSnapshot,
                count = ScenarioQuizViewModel.AI_BANK_COUNT
            )
        }

        if (freshBank.any { it.id in QuizSessionStore.usedAiQuizBankIds }) {
            if (focusCategory == EnvironmentRepository.CATEGORY_ALL) {
                QuizSessionStore.usedAiQuizBankIds.clear()
            } else {
                val categoryIds = bank.filter { it.category == focusCategory }.map { it.id }.toSet()
                QuizSessionStore.usedAiQuizBankIds.removeAll(categoryIds)
            }
        }
        QuizSessionStore.usedAiQuizBankIds.addAll(freshBank.map { it.id })

        val offlineQuestions = freshBank.map {
            ScenarioQuizViewModel.toUiQuestion(it, isAiGenerated = false)
        }
        return PreparedAiQuizSession(
            aiResult = aiResult,
            focusCategory = focusCategory,
            mergedQuestions = aiResult.questions + offlineQuestions
        )
    }
}
