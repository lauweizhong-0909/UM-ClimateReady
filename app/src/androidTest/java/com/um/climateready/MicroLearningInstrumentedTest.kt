package com.um.climateready

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.um.climateready.core.util.LearningDataHelper
import com.um.climateready.data.repository.AssessmentRepository
import com.um.climateready.data.repository.LearningRepository
import com.um.climateready.databinding.BottomSheetLessonDetailBinding
import com.um.climateready.feature.learning.LessonAdapter
import com.um.climateready.feature.learning.LearningVisualMapper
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

    @Test
    fun allUnitAndSectionVisualDrawablesResolveAndLoad() {
        val units = learningRepository.getLearningUnits()
        assertEquals(12, units.size)

        units.forEach { unit ->
            LearningDataHelper.getVisualSlots(unit).forEach { (slotName, visual) ->
                assertNotNull("${unit.id}.$slotName must be present", visual)
                val resId = LearningVisualMapper.resolveDrawableRes(visual!!.imageResName)
                assertTrue(
                    "${unit.id}.$slotName must not fall back to placeholder",
                    resId != R.drawable.ic_learning_placeholder
                )
                assertNotNull(
                    "${unit.id}.$slotName drawable must load cleanly on Android",
                    ContextCompat.getDrawable(appContext, resId)
                )
            }
        }
    }

    @Test
    fun lessonCardAndDetailLayoutsBindAll12UnitsWithoutCrash() {
        val themedContext = ContextThemeWrapper(appContext, R.style.Theme_UMClimateReady)
        val units = learningRepository.getLearningUnits()
        val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)

        // Verify LessonAdapter card inflation, visual binding, and measure/layout for all 12 units
        val adapter = LessonAdapter(units) {}
        val parent = FrameLayout(themedContext)
        for (i in 0 until adapter.itemCount) {
            val holder = adapter.onCreateViewHolder(parent, adapter.getItemViewType(i))
            adapter.onBindViewHolder(holder, i)
            assertEquals(View.VISIBLE, holder.binding.ivUnitThumbnail.visibility)
            assertFalse(holder.binding.ivUnitThumbnail.contentDescription.isNullOrBlank())
            holder.itemView.measure(widthSpec, heightSpec)
            holder.itemView.layout(0, 0, holder.itemView.measuredWidth, holder.itemView.measuredHeight)
        }

        // Verify bottom_sheet_lesson_detail.xml inflates, binds all section visuals, and lays out cleanly
        val inflater = LayoutInflater.from(themedContext)
        val detailBinding = BottomSheetLessonDetailBinding.inflate(inflater, parent, false)
        units.forEach { unit ->
            detailBinding.tvDetailTitle.text = unit.title
            detailBinding.tvDetailSummary.text = unit.summary
            detailBinding.tvDetailRealWorldExample.text = unit.realWorldExample
            detailBinding.tvDetailUmTip.text = unit.umStudentTip
            detailBinding.tvDetailTakeaway.text = unit.takeaway

            val pairs = listOf(
                detailBinding.ivDetailHeroVisual to unit.unitVisual,
                detailBinding.ivSummaryVisual to unit.summaryVisual,
                detailBinding.ivExampleVisual to unit.exampleVisual,
                detailBinding.ivTipVisual to unit.tipVisual,
                detailBinding.ivKcVisual to unit.knowledgeCheck?.visual,
                detailBinding.ivTakeawayVisual to unit.takeawayVisual
            )
            pairs.forEach { (imageView, visual) ->
                assertNotNull(visual)
                imageView.setImageResource(LearningVisualMapper.resolveDrawableRes(visual!!.imageResName))
                imageView.contentDescription = visual.altText
                assertEquals(View.VISIBLE, imageView.visibility)
                assertFalse(imageView.contentDescription.isNullOrBlank())
            }
            detailBinding.root.measure(widthSpec, heightSpec)
            detailBinding.root.layout(0, 0, detailBinding.root.measuredWidth, detailBinding.root.measuredHeight)
            assertTrue(detailBinding.root.measuredHeight > 0)
        }
    }
}
