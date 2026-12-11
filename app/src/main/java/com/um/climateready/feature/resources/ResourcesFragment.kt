package com.um.climateready.feature.resources

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.um.climateready.R
import com.um.climateready.databinding.FragmentResourcesBinding

class ResourcesFragment : Fragment() {

    private var _binding: FragmentResourcesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ResourcesViewModel by viewModels()
    private lateinit var resourceAdapter: ResourceAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResourcesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        resourceAdapter = ResourceAdapter(emptyList())
        binding.rvClimateResources.layoutManager = LinearLayoutManager(requireContext())
        binding.rvClimateResources.adapter = resourceAdapter

        viewModel.filteredResources.observe(viewLifecycleOwner) { filtered ->
            resourceAdapter.updateData(filtered)
            binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            binding.rvClimateResources.visibility = if (filtered.isEmpty()) View.INVISIBLE else View.VISIBLE
        }

        binding.etSearchResources.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.chipGroupCategories.setOnCheckedStateChangeListener { _, checkedIds ->
            val category = when (checkedIds.firstOrNull()) {
                R.id.chip_rain -> "HEAVY_RAIN"
                R.id.chip_heat -> "EXTREME_HEAT"
                R.id.chip_haze -> "HAZE_AIR_QUALITY"
                R.id.chip_climate -> "CLIMATE_CHANGE"
                else -> "ALL"
            }
            viewModel.setCategory(category)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
