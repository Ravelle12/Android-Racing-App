package com.ravetech.drive.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.data.local.RunDao
import com.ravetech.drive.data.local.RunEntity
import com.ravetech.drive.domain.model.RaceRun
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val runDao: RunDao
) : ViewModel() {

    private val _sortOption = MutableStateFlow("newest")
    val sortOption: StateFlow<String> = _sortOption.asStateFlow()

    val runs: StateFlow<List<RaceRun>> = runDao.getAll()
        .map { entities ->
            val list = entities.map { it.toRaceRun() }
            when (_sortOption.value) {
                "fastest" -> list.sortedBy { it.et }
                "trap" -> list.sortedByDescending { it.trapSpeedKph }
                else -> list.sortedByDescending { it.timestampMs }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sort(option: String) {
        _sortOption.value = option
    }

    fun deleteRun(run: RaceRun) {
        viewModelScope.launch {
            runDao.deleteById(run.id)
        }
    }

    private fun RunEntity.toRaceRun() = RaceRun(
        id = id,
        userId = userId,
        et = et,
        split60ft = split60ft,
        split330ft = split330ft,
        split660ft = split660ft,
        split1000ft = split1000ft,
        split1320ft = et,
        trapSpeedKph = trapSpeedKph,
        time0to60 = time0to60,
        time0to100 = time0to100,
        time0to160 = time0to160,
        time0to200 = time0to200,
        timestampMs = timestampMs
    )
}
