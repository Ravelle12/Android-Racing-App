package com.ravetech.drive.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.data.remote.FirebaseAuthService
import com.ravetech.drive.data.remote.FirebaseRaceService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LobbyUiState(
    val isInRoom: Boolean = false,
    val isHost: Boolean = false,
    val roomCode: String = "",
    val joinCode: String = "",
    val roomStatus: String = "waiting",
    val opponentConnected: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LobbyViewModel @Inject constructor(
    private val raceService: FirebaseRaceService,
    private val authService: FirebaseAuthService
) : ViewModel() {

    private val _uiState = MutableStateFlow(LobbyUiState())
    val uiState: StateFlow<LobbyUiState> = _uiState.asStateFlow()

    fun updateJoinCode(code: String) {
        _uiState.value = _uiState.value.copy(joinCode = code.uppercase().take(4))
    }

    fun createRoom() {
        val uid = authService.currentUser.value?.uid ?: "anon-${System.currentTimeMillis()}"
        viewModelScope.launch {
            try {
                val code = raceService.createRoom(uid)
                _uiState.value = _uiState.value.copy(
                    isInRoom = true,
                    isHost = true,
                    roomCode = code,
                    error = null
                )
                observeRoom(code)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun joinRoom() {
        val code = _uiState.value.joinCode.uppercase()
        if (code.length != 4) return
        val uid = authService.currentUser.value?.uid ?: "anon-${System.currentTimeMillis()}"
        viewModelScope.launch {
            try {
                raceService.joinRoom(code, uid)
                _uiState.value = _uiState.value.copy(
                    isInRoom = true,
                    isHost = false,
                    roomCode = code,
                    error = null
                )
                observeRoom(code)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    private fun observeRoom(code: String) {
        viewModelScope.launch {
            raceService.observeRoom(code).collect { room ->
                room ?: return@collect
                _uiState.value = _uiState.value.copy(
                    roomStatus = room.status,
                    opponentConnected = room.guestId != null
                )
            }
        }
    }
}
