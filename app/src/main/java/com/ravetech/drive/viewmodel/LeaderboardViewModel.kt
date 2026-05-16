package com.ravetech.drive.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.data.remote.FirebaseAuthService
import com.ravetech.drive.data.remote.FirebaseRunService
import com.ravetech.drive.domain.model.RaceRun
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val runService: FirebaseRunService,
    private val authService: FirebaseAuthService
) : ViewModel() {

    private val _leaderboard = MutableStateFlow<List<RaceRun>>(emptyList())
    val leaderboard: StateFlow<List<RaceRun>> = _leaderboard.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val currentUserId: StateFlow<String?> = MutableStateFlow(authService.currentUser.value?.uid)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                _leaderboard.value = runService.getLeaderboard()
            } catch (e: Exception) {
                // retain previous list on error
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
