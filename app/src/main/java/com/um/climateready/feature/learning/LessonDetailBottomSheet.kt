package com.um.climateready.feature.learning

import android.content.DialogInterface
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.um.climateready.R
import com.um.climateready.core.model.KnowledgeCheck
import com.um.climateready.core.model.LearningUnit
import com.um.climateready.core.model.LessonVisual
import com.um.climateready.core.util.LearningDataHelper
import com.um.climateready.data.repository.LearningRepository
import com.um.climateready.databinding.BottomSheetLessonDetailBinding

/**
 * Full-detail BottomSheetDialogFragment for a single Micro-Learning unit.
 *
 * Displays lesson content, interactive CCNA-style Knowledge Check (persisting the
 * selected option across screen rotation), Key Takeaway banner, and "Mark as Completed"
 * toggle persisted via [LearningRepository]. Emits a Fragment Result upon dismissal so
 * [LearningFragment] refreshes reliably even after configuration changes.
 */
class LessonDetailBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetLessonDetailBinding? = null
    private val binding get() = _binding!!

    private var selectedOptionId: String? = null
    private var hasKnowledgeCheck: Boolean = false
    private var selectedTabIndex: Int = 0
    private var pendingStatusMessage: String? = null

    companion object {
        const val REQUEST_KEY_LESSON_UPDATED = "request_key_lesson_updated"
        const val RESULT_STATUS_MESSAGE = "result_status_message"
        private const val ARG_UNIT_ID = "unit_id"
        private const val STATE_SELECTED_OPTION_ID = "state_selected_option_id"
        private const val STATE_SELECTED_TAB = "state_selected_tab"

        fun newInstance(unit: LearningUnit): LessonDetailBottomSheet {
            return LessonDetailBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_UNIT_ID, unit.id)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetLessonDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        val bottomSheet = (dialog as? BottomSheetDialog)
            ?.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
        if (bottomSheet != null) {
            BottomSheetBehavior.from(bottomSheet).apply {
                skipCollapsed = true
                state = BottomSheetBehavior.STATE_EXPANDED
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, systemBars.bottom)
            insets
        }

        selectedOptionId = savedInstanceState?.getString(STATE_SELECTED_OPTION_ID)
        selectedTabIndex = savedInstanceState?.getInt(STATE_SELECTED_TAB, 0) ?: 0

        val unitId = arguments?.getString(ARG_UNIT_ID)
        val repository = LearningRepository(requireContext())
        val unit = repository.getUnitById(unitId)
        if (unit == null) {
            pendingStatusMessage = getString(R.string.learning_error_unit_not_found)
            dismissAllowingStateLoss()
            return
        }

        bindLessonContent(unit)
        bindKnowledgeCheck(unit.knowledgeCheck, unit.title)
        bindCompleteButton(unit, repository)
        setupSectionTabs()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedOptionId?.let { outState.putString(STATE_SELECTED_OPTION_ID, it) }
        outState.putInt(STATE_SELECTED_TAB, selectedTabIndex)
    }

    private fun setupSectionTabs() {
        binding.tabLessonSections.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                selectedTabIndex = tab.position
                applyActiveTab(tab.position)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        binding.tabLessonSections.getTabAt(selectedTabIndex)?.select()
        applyActiveTab(selectedTabIndex)
    }

    private fun applyActiveTab(index: Int) {
        binding.sectionTabOverview.visibility = if (index == 0) View.VISIBLE else View.GONE
        binding.sectionTabCampusTip.visibility = if (index == 1) View.VISIBLE else View.GONE
        binding.sectionTabQuiz.visibility = if (index == 2) View.VISIBLE else View.GONE
    }

    private fun formatTipWithBoldKeyPhrases(raw: String): CharSequence {
        val builder = SpannableStringBuilder(raw)
        val keyPhrases = listOf(
            "PJ Gate", "KL Gate", "KK2", "KK10", "KK12", "PKU UM", "UMSDC", "APIMS", "MET Malaysia",
            "covered walkways", "flash flood", "waterlogging", "N95", "PM2.5", "hydrate",
            "dehydration", "heatstroke", "heat exhaustion", "shuttle bus", "indoor", "shade",
            "drainage", "3:30 PM", "6:00 PM", "Rimba Ilmu"
        )
        var boldCount = 0
        for (phrase in keyPhrases) {
            if (boldCount >= 5) break
            val start = raw.indexOf(phrase, ignoreCase = true)
            if (start >= 0) {
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    start + phrase.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                boldCount++
            }
        }
        return builder
    }

    private fun bindLessonContent(unit: LearningUnit) {
        with(binding) {
            tvDetailCategoryBadge.text = categoryLabel(unit.category)
            tvDetailTitle.text = unit.title
            tvDetailSummary.text = unit.summary
            tvDetailRealWorldExample.text = unit.realWorldExample
            tvDetailUmTip.text = formatTipWithBoldKeyPhrases(unit.umStudentTip)
            tvDetailTakeaway.text = unit.takeaway

            bindVisualSlot(ivDetailHeroVisual, tvDetailHeroCaption, unit.unitVisual, unit.title)
            bindVisualSlot(
                ivSummaryVisual,
                tvSummaryCaption,
                unit.summaryVisual,
                getString(R.string.learning_section_summary)
            )
            bindVisualSlot(
                ivExampleVisual,
                tvExampleCaption,
                unit.exampleVisual,
                getString(R.string.learning_section_example)
            )
            bindVisualSlot(
                ivTipVisual,
                tvTipCaption,
                unit.tipVisual,
                getString(R.string.learning_section_um_tip)
            )
            bindVisualSlot(
                ivTakeawayVisual,
                tvTakeawayCaption,
                unit.takeawayVisual,
                getString(R.string.learning_section_takeaway)
            )
        }
    }

    private fun bindVisualSlot(
        imageView: ShapeableImageView,
        captionView: TextView,
        visual: LessonVisual?,
        sectionTitle: String
    ) {
        if (visual == null || visual.imageResName.isBlank()) {
            imageView.visibility = View.GONE
            captionView.visibility = View.GONE
            return
        }

        imageView.visibility = View.VISIBLE
        imageView.setImageResource(LearningVisualMapper.resolveDrawableRes(visual.imageResName))
        imageView.contentDescription = visual.altText.takeIf { it.isNotBlank() }
            ?: getString(R.string.learning_cd_section_visual, sectionTitle)

        if (visual.caption.isNotBlank()) {
            captionView.visibility = View.VISIBLE
            captionView.text = visual.caption
        } else {
            captionView.visibility = View.GONE
        }
    }

    private fun bindKnowledgeCheck(kc: KnowledgeCheck?, unitTitle: String) {
        if (kc == null || kc.options.isEmpty()) {
            hasKnowledgeCheck = false
            binding.cardKnowledgeCheck.visibility = View.GONE
            return
        }

        hasKnowledgeCheck = true
        binding.cardKnowledgeCheck.visibility = View.VISIBLE
        with(binding) {
            tvKcQuestion.text = kc.question
            bindVisualSlot(
                ivKcVisual,
                tvKcCaption,
                kc.visual,
                "$unitTitle ${getString(R.string.learning_section_knowledge_check)}"
            )

            val optionButtons = listOf(btnOptionA, btnOptionB, btnOptionC, btnOptionD)
            optionButtons.forEachIndexed { index, btn ->
                val option = kc.options.getOrNull(index)
                if (option == null) {
                    btn.visibility = View.GONE
                } else {
                    btn.visibility = View.VISIBLE
                    btn.isEnabled = true
                    btn.text = getString(R.string.learning_option_format, option.id, option.text)
                    btn.tag = option.id
                    btn.setOnClickListener { clickedBtn ->
                        val chosenId = clickedBtn.tag as? String ?: return@setOnClickListener
                        onOptionSelected(chosenId, kc, optionButtons)
                    }
                }
            }

            // Restore prior answer state after screen rotation if the saved ID matches a valid option
            val restoredId = selectedOptionId
            if (!restoredId.isNullOrBlank() && kc.options.any { it.id == restoredId }) {
                onOptionSelected(restoredId, kc, optionButtons)
            } else {
                selectedOptionId = null
            }
        }
    }

    private fun onOptionSelected(
        selectedId: String,
        kc: KnowledgeCheck,
        buttons: List<MaterialButton>
    ) {
        selectedOptionId = selectedId
        val ctx = requireContext()
        val correctGreen = ContextCompat.getColor(ctx, R.color.learning_answer_correct_bg)
        val incorrectRed = ContextCompat.getColor(ctx, R.color.learning_answer_wrong_bg)
        val white = ContextCompat.getColor(ctx, R.color.white)

        buttons.filter { it.isVisible }.forEach { btn ->
            btn.isEnabled = false

            val optionId = btn.tag as? String
            when {
                optionId == kc.correctOptionId -> {
                    btn.backgroundTintList = ColorStateList.valueOf(correctGreen)
                    btn.setTextColor(white)
                    btn.strokeWidth = 0
                }
                optionId == selectedId -> {
                    btn.backgroundTintList = ColorStateList.valueOf(incorrectRed)
                    btn.setTextColor(white)
                    btn.strokeWidth = 0
                }
            }
        }

        binding.cardExplanation.visibility = View.VISIBLE
        binding.tvKcExplanation.text = kc.explanation
        binding.cardQuizUnlockHint.visibility = View.GONE
        binding.btnMarkComplete.alpha = 1f
    }

    private fun jumpToQuizTab() {
        binding.tabLessonSections.getTabAt(2)?.select()
        binding.scrollLessonDetail.post {
            _binding?.let { b ->
                b.scrollLessonDetail.smoothScrollTo(0, b.tabLessonSections.top)
            }
        }
    }

    private fun bindCompleteButton(unit: LearningUnit, repository: LearningRepository) {
        updateCompleteButtonState(unit.isCompleted)

        binding.cardQuizUnlockHint.setOnClickListener {
            jumpToQuizTab()
        }

        binding.btnMarkComplete.setOnClickListener {
            val newState = !unit.isCompleted
            if (newState && hasKnowledgeCheck && selectedOptionId == null) {
                jumpToQuizTab()
                Snackbar.make(
                    binding.root,
                    R.string.learning_snackbar_answer_quiz,
                    Snackbar.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            repository.toggleCompletion(unit.id, newState)
            unit.isCompleted = newState
            updateCompleteButtonState(newState)

            val message = if (newState) {
                getString(R.string.learning_toast_completed, unit.title)
            } else {
                getString(R.string.learning_toast_incomplete, unit.title)
            }

            if (newState) {
                pendingStatusMessage = message
                dismiss()
            } else {
                Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateCompleteButtonState(isCompleted: Boolean) {
        val ctx = requireContext()
        val quizLocked = !isCompleted && hasKnowledgeCheck && selectedOptionId == null
        binding.cardQuizUnlockHint.visibility = if (quizLocked) View.VISIBLE else View.GONE

        with(binding.btnMarkComplete) {
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            if (isCompleted) {
                text = getString(R.string.learning_btn_completed_undo)
                backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.learning_complete_bg)
                alpha = 1f
            } else {
                text = getString(R.string.learning_btn_mark_complete)
                backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.learning_incomplete_bg)
                alpha = if (quizLocked) 0.55f else 1f
            }
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        val resultBundle = Bundle().apply {
            pendingStatusMessage?.let { putString(RESULT_STATUS_MESSAGE, it) }
        }
        parentFragmentManager.setFragmentResult(REQUEST_KEY_LESSON_UPDATED, resultBundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun categoryLabel(category: String): String = when (category) {
        LearningDataHelper.CATEGORY_HEAVY_RAIN -> getString(R.string.learning_category_rain)
        LearningDataHelper.CATEGORY_EXTREME_HEAT -> getString(R.string.learning_category_heat)
        LearningDataHelper.CATEGORY_HAZE -> getString(R.string.learning_category_haze)
        else -> category
    }
}
