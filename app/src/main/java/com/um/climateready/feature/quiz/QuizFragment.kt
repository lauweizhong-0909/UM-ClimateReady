
package com.um.climateready.feature.quiz

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.databinding.FragmentQuizBinding
import com.um.climateready.BuildConfig
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
class QuizFragment : Fragment() {

    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ScenarioQuizViewModel by viewModels()

    private val aiClient = AiQuestionClient(
        BuildConfig.AI_API_KEY
    )

    private val questionProvider = QuizQuestionProvider { scenario ->
        aiClient.generateQuestion(scenario)
    }
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizBinding.inflate(
            inflater, container, false
        )
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnStartScenarioQuiz.setOnClickListener {
            startQuiz()
        }

        binding.btnSubmitAnswer.setOnClickListener {
            submitAnswer()
        }

        binding.btnNextQuestion.setOnClickListener {
            if (viewModel.isFinished()) {
                finishQuiz(showToast = true)
            } else if (viewModel.nextQuestion()) {
                displayQuestion()
            }
        }

        restoreQuizState()
    }

    private fun restoreQuizState() {
        if (viewModel.isCompleted) {
            binding.introCard.visibility = View.GONE
            binding.quizContainer.visibility = View.VISIBLE
            finishQuiz(showToast = false)
            return
        }

        val currentQuestion = viewModel.getCurrentQuestion() ?: return
        binding.introCard.visibility = View.GONE
        binding.quizContainer.visibility = View.VISIBLE
        displayQuestion()

        val savedAnswer = viewModel.selectedAnswer
        if (savedAnswer != null) {
            when (savedAnswer) {
                "A" -> binding.rbA.isChecked = true
                "B" -> binding.rbB.isChecked = true
                "C" -> binding.rbC.isChecked = true
                "D" -> binding.rbD.isChecked = true
            }
            val isCorrect = savedAnswer == currentQuestion.correctAnswer
            showAnswerFeedback(isCorrect)
        }
    }

    private fun startQuiz() {
        val dataManager =
            AssetDataManager.getInstance(requireContext())

        val scenarios = dataManager.scenarioQuestions

        val selectedQuestions = scenarios
            .groupBy { it.category }
            .values
            .mapNotNull { it.randomOrNull() }
            .shuffled()
            .take(3)

        if (selectedQuestions.size < 3) {
            Toast.makeText(
                requireContext(),
                "Not enough scenario categories.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        binding.btnStartScenarioQuiz.isEnabled = false
        val originalText = binding.btnStartScenarioQuiz.text
        binding.btnStartScenarioQuiz.text = "Loading questions..."

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val questions = withContext(Dispatchers.IO) {
                    selectedQuestions.map { source ->
                        val fallback = QuizUiQuestion(
                            question = source.scenario,
                            options = source.options.associate {
                                it.id to it.text
                            },
                            correctAnswer = source.correctOptionId,
                            explanation = source.explanation,
                            category = source.category,
                            relatedLearningUnitId =
                                source.relatedLearningUnitId
                        )

                        val generated = questionProvider.getQuestion(
                            scenario = source.scenario,
                            fallback = fallback
                        )

                        if (generated.category == source.category) {
                            generated
                        } else {
                            fallback
                        }
                    }
                }

                viewModel.resetQuiz()

                questions.forEach {
                    viewModel.addQuestion(it)
                }

                binding.introCard.visibility = View.GONE
                binding.quizContainer.visibility = View.VISIBLE
                binding.rgAnswers.visibility = View.VISIBLE

                displayQuestion()
            } finally {
                _binding?.btnStartScenarioQuiz?.apply {
                    isEnabled = true
                    text = originalText
                }
            }
        }
    }


    private fun displayQuestion() {
        val question =
            viewModel.getCurrentQuestion() ?: return

        binding.tvProgress.text =
            "Question ${viewModel.currentQuestionIndex + 1} of 3"

        binding.tvQuestion.text = question.question

        binding.rbA.text = "A. ${question.options["A"].orEmpty()}"
        binding.rbB.text = "B. ${question.options["B"].orEmpty()}"
        binding.rbC.text = "C. ${question.options["C"].orEmpty()}"
        binding.rbD.text = "D. ${question.options["D"].orEmpty()}"

        binding.rgAnswers.clearCheck()

        listOf(
            binding.rbA,
            binding.rbB,
            binding.rbC,
            binding.rbD
        ).forEach {
            it.isEnabled = true
        }

        binding.btnSubmitAnswer.visibility = View.VISIBLE
        binding.tvExplanation.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.GONE
    }

    private fun submitAnswer() {
        val selectedId = binding.rgAnswers.checkedRadioButtonId

        if (selectedId == -1) {
            Toast.makeText(
                requireContext(),
                "Please select an answer.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val answer = when (selectedId) {
            binding.rbA.id -> "A"
            binding.rbB.id -> "B"
            binding.rbC.id -> "C"
            binding.rbD.id -> "D"
            else -> return
        }

        val isCorrect = viewModel.selectAnswer(answer)
        showAnswerFeedback(isCorrect)
    }

    private fun showAnswerFeedback(isCorrect: Boolean) {
        val result = if (isCorrect) {
            "Correct!"
        } else {
            "Incorrect."
        }

        binding.tvExplanation.text =
            "$result\n\n${viewModel.getExplanation().orEmpty()}"

        binding.tvExplanation.visibility = View.VISIBLE
        binding.btnSubmitAnswer.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.VISIBLE

        listOf(
            binding.rbA,
            binding.rbB,
            binding.rbC,
            binding.rbD
        ).forEach {
            it.isEnabled = false
        }

        binding.btnNextQuestion.text =
            if (viewModel.isFinished()) {
                "View Results"
            } else {
                "Next Question"
            }
    }

    private fun finishQuiz(showToast: Boolean = true) {
        viewModel.markCompleted()
        binding.tvProgress.text = "Quiz Completed!"
        binding.tvQuestion.text =
            "Your Score: ${viewModel.score} / 3"

        binding.rgAnswers.visibility = View.GONE
        binding.tvExplanation.visibility = View.GONE
        binding.btnSubmitAnswer.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.GONE

        if (showToast) {
            Toast.makeText(
                requireContext(),
                "Quiz completed!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
