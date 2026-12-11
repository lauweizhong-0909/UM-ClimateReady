package com.um.climateready.feature.shell

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.util.AssessmentAttempt
import com.um.climateready.core.util.DeviceAreaLocation
import com.um.climateready.core.util.DeviceLocationProvider
import com.um.climateready.core.util.PostTestUnlockStatus
import com.um.climateready.data.repository.AssessmentRepository
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.LearningRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeDashboardState(
    val envStatus: EnvironmentalStatus,
    val totalUnits: Int,
    val completedUnits: Int,
    val preAttempt: AssessmentAttempt?,
    val postAttempt: AssessmentAttempt?,
    val unlockStatus: PostTestUnlockStatus
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val assessmentRepository = AssessmentRepository(application)
    private val learningRepository = LearningRepository(application)
    private val environmentRepository = EnvironmentRepository(application)

    private val _dashboardState = MutableLiveData<HomeDashboardState>()
    val dashboardState: LiveData<HomeDashboardState> = _dashboardState

    fun refreshDashboard() {
        val currentSnapshot = buildLocalState(environmentRepository.fetchEnvironmentalStatus())
        _dashboardState.value = currentSnapshot

        viewModelScope.launch {
            val liveEnv = withContext(Dispatchers.IO) {
                environmentRepository.fetchLiveFromNetwork()
            }
            _dashboardState.value = buildLocalState(liveEnv)
        }
    }

    suspend fun refreshSavedLocation(): DeviceAreaLocation = withContext(Dispatchers.IO) {
        val updated = DeviceLocationProvider.resolveCurrentOrSavedLocation(getApplication())
        environmentRepository.fetchLiveFromNetwork()
        updated
    }

    private fun buildLocalState(env: EnvironmentalStatus): HomeDashboardState {
        val total = learningRepository.getTotalUnitCount().let { if (it > 0) it else 12 }
        val completed = learningRepository.getCompletedCount().coerceAtMost(total)
        return HomeDashboardState(
            envStatus = env,
            totalUnits = total,
            completedUnits = completed,
            preAttempt = assessmentRepository.getLatestPreAttempt(),
            postAttempt = assessmentRepository.getLatestPostAttempt(),
            unlockStatus = assessmentRepository.getPostTestUnlockStatus()
        )
    }
}
