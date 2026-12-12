package com.um.climateready.feature.explorer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.um.climateready.databinding.ItemGreenhouseStepBinding

class GreenhouseStepAdapter(
    private val steps: List<GreenhouseStep>
) : RecyclerView.Adapter<GreenhouseStepAdapter.StepViewHolder>() {

    class StepViewHolder(val binding: ItemGreenhouseStepBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StepViewHolder {
        val binding = ItemGreenhouseStepBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return StepViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StepViewHolder, position: Int) {
        val step = steps[position]
        with(holder.binding) {
            tvCarouselStepBadge.text = "STEP ${step.stepNumber} OF ${steps.size}"
            carouselGreenhouseDiagram.setStep(step.stepNumber)
            tvCarouselStepTitle.text = step.title
            tvCarouselStepSummary.text = step.description
        }
    }

    override fun getItemCount(): Int = steps.size
}
