package com.ravetech.drive.auto

import androidx.car.app.Screen
import androidx.car.app.Session
import android.content.Intent

class RaveTechSession : Session() {

    override fun onCreateScreen(intent: Intent): Screen {
        return HomeScreen(carContext)
    }
}
