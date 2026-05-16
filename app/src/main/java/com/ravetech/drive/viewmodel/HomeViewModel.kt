package com.ravetech.drive.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.data.local.RunDao
import com.ravetech.drive.data.local.RunEntity
import com.ravetech.drive.domain.model.RaceRun
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(runDao: RunDao) : ViewModel() {

    val recentRuns: StateFlow<List<RaceRun>> = runDao.getAll()
        .map { entities -> entities.map { it.toRaceRun() }.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
