package com.ravetech.drive

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ravetech.drive.service.DriveService
import com.ravetech.drive.ui.MainNavGraph
import com.ravetech.drive.ui.theme.RaveTechTheme
import com.ravetech.drive.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Start DriveService so GPS + BT is always tracking
        startForegroundService(Intent(this, DriveService::class.java))

        setContent {
            RaveTechTheme {
                MainNavGraph(startLoggedIn = mainViewModel.isLoggedIn)
            }
        }
    }
}
