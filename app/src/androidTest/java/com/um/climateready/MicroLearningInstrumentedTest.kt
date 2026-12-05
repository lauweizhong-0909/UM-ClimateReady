package com.um.climateready

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.um.climateready.core.util.LearningDataHelper
import com.um.climateready.data.repository.AssessmentRepository
import com.um.climateready.data.repository.LearningRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests verifying Module 2 repository asset loading, SharedPreferences
 * persistence, and cross-module Post-Test unlock sync on Android context.
 */
@RunWith(AndroidJUnit4::class)
class MicroLearningInstrumentedTest {

    private lateinit var appContext: Context
    private lateinit var learningRepository: LearningRepository
    private lateinit var assessmentRepository: AssessmentRepository
    private lateinit var initialCompletedIds: Set<String>

    @Before
    fun setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().targetContext
        learningRepository = LearningRepository(appContext)
        assessmentRepository = AssessmentRepository(appContext)
        initialCompletedIds = learningRepository.getLearningUnits()
            .filter { it.isCompleted }
            .map { it.id }
            .toSet()

        // Start each test from a clean 0/12 state
        learningRepository.getLearningUnits().forEach { unit ->
            learningRepository.toggleCompletion(unit.id, false)
        }
    }

    @After
    fun tearDown() {
        learningRepository.getLearningUnits().forEach { unit ->
            learningRepository.toggleCompletion(unit.id, unit.id in initialCompletedIds)
        }
    }

    @Test
    fun repositoryLoads12UnitsAndFiltersByCategory() {
        assertEquals(12, learningRepository.getTotalUnitCount())
        assertEquals(12, learningRepository.getFilteredUnits(LearningDataHelper.CATEGORY_ALL).size)
        assertEquals(4, learningRepository.getFilteredUnits(LearningDataHelper.CATEGORY_HEAVY_RAIN).size)
        assertEquals(4, learningRepository.getFilteredUnits(LearningDataHelper.CATEGORY_EXTREME_HEAT).size)
        assertEquals(4, learningRepository.getFilteredUnits(LearningDataHelper.CATEGORY_HAZE).size)
        assertNotNull(learningRepository.getUnitById("rain_01"))
    }

    @Test
    fun completionTogglesPersistAndSyncWithAssessmentPostTestUnlock() {
        assertEquals(0, learningRepository.getCompletedCount())
        assertFalse(learningRepository.isPostTestUnlocked())
        assertFalse(assessmentRepository.getPostTestUnlockStatus().isUnlocked)

        val unlockSet = listOf(
            "RAIN_01", "RAIN_02", "RAIN_03",
            "HEAT_01", "HEAT_02", "HEAT_03",
            "HAZE_01", "HAZE_02", "HAZE_03"
        )
        unlockSet.forEach { learningRepository.toggleCompletion(it, true) }

        val freshRepoInstance = LearningRepository(appContext)
        assertEquals(9, freshRepoInstance.getCompletedCount())
        assertEquals(3, freshRepoInstance.getCompletedCountByCategory(LearningDataHelper.CATEGORY_HEAVY_RAIN))
        assertEquals(3, freshRepoInstance.getCompletedCountByCategory(LearningDataHelper.CATEGORY_EXTREME_HEAT))
        assertEquals(3, freshRepoInstance.getCompletedCountByCategory(LearningDataHelper.CATEGORY_HAZE))
        assertTrue(freshRepoInstance.isPostTestUnlocked())

        val assessmentUnlock = assessmentRepository.getPostTestUnlockStatus()
        assertTrue(assessmentUnlock.isUnlocked)
        assertEquals(9, assessmentUnlock.completedTotal)
    }
}
