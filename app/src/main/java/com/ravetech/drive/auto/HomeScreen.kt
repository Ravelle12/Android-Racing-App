package com.ravetech.drive.auto

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.ravetech.drive.service.DriveService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class HomeScreen(carContext: CarContext) : Screen(carContext) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var speedText = "0 km/h"
    private var gpsStatus = "GPS: Connecting…"

    init {
        scope.launch {
            DriveService.telemetry.collect { telemetry ->
                speedText = "${telemetry.speedKph.toInt()} km/h"
                invalidate()
            }
        }
        scope.launch {
            DriveService.connectionState.collect { state ->
                gpsStatus = when (state) {
                    is com.ravetech.drive.data.bluetooth.ConnectionState.Connected ->
                        "Draggy: Connected"
                    is com.ravetech.drive.data.bluetooth.ConnectionState.Connecting ->
                        "Draggy: Connecting…"
                    is com.ravetech.drive.data.bluetooth.ConnectionState.Disconnected ->
                        "Draggy: Disconnected"
                }
                invalidate()
            }
        }
    }

    override fun onGetTemplate(): Template {
        val speedRow = Row.Builder()
            .setTitle("Speed")
            .addText(speedText)
            .build()

        val gpsRow = Row.Builder()
            .setTitle("Connection")
            .addText(gpsStatus)
            .build()

        val raceAction = Action.Builder()
            .setTitle("Race Mode")
            .setOnClickListener {
                screenManager.push(RaceScreen(carContext))
            }
            .build()

        val historyAction = Action.Builder()
            .setTitle("History")
            .setOnClickListener {
                screenManager.push(HistoryScreen(carContext))
            }
            .build()

        val pane = Pane.Builder()
            .addRow(speedRow)
            .addRow(gpsRow)
            .addAction(raceAction)
            .addAction(historyAction)
            .build()

        return PaneTemplate.Builder(pane)
            .setHeaderAction(Action.APP_ICON)
            .build()
    }

    override fun onStop() {
        super.onStop()
        scope.cancel()
    }
}
