package com.ravetech.drive.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.data.local.RunDao
import com.ravetech.drive.data.local.RunEntity
import com.ravetech.drive.domain.model.OpponentPosition
import com.ravetech.drive.domain.model.LiveTelemetry
import com.ravetech.drive.service.DriveService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiveRaceViewModel @Inject constructor() : ViewModel() {

    val telemetry: StateFlow<LiveTelemetry> = DriveService.telemetry

    private val _opponentPosition = MutableStateFlow<OpponentPosition?>(null)
    val opponentPosition: StateFlow<OpponentPosition?> = _opponentPosition.asStateFlow()

    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    init {
        viewModelScope.launch {
            DriveService.telemetry.collect { t ->
                if (t.split1320ft != null) {
                    _isFinished.value = true
                }
            }
        }
    }

    fun setOpponentPosition(pos: OpponentPosition?) {
        _opponentPosition.value = pos
    }
}
