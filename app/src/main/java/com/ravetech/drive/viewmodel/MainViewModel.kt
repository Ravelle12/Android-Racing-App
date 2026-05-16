package com.ravetech.drive.viewmodel

import android.bluetooth.BluetoothDevice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.data.bluetooth.ConnectionState
import com.ravetech.drive.data.remote.FirebaseAuthService
import com.ravetech.drive.service.DriveService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    val authService: FirebaseAuthService
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = DriveService.connectionState

    val isLoggedIn: Boolean
        get() = authService.currentUser.value != null
}
