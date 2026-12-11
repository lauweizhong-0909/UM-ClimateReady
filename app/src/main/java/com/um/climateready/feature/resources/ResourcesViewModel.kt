package com.um.climateready.feature.resources

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.core.model.ClimateResource

class ResourcesViewModel(application: Application) : AndroidViewModel(application) {

    private val allResources: List<ClimateResource> =
        AssetDataManager.getInstance(application).climateResources

    var currentQuery: String = ""
        private set

    var selectedCategory: String = "ALL"
        private set

    private val _filteredResources = MutableLiveData<List<ClimateResource>>(allResources)
    val filteredResources: LiveData<List<ClimateResource>> = _filteredResources

    fun setQuery(query: String) {
        currentQuery = query
        recompute()
    }

    fun setCategory(category: String) {
        selectedCategory = category
        recompute()
    }

    private fun recompute() {
        _filteredResources.value = ResourceFilter.filter(allResources, currentQuery, selectedCategory)
    }
}
