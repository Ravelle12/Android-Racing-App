package com.ravetech.drive.auto

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.ravetech.drive.data.local.RunEntity
import com.ravetech.drive.service.DriveService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryScreen(carContext: CarContext) : Screen(carContext) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var runs: List<RunEntity> = emptyList()

    init {
        // Note: In a full implementation, RunDao would be injected via a repository
        // Here we illustrate the pattern with a placeholder observer
        scope.launch {
            // Placeholder: observe runs from DriveService companion state
            // In production, use a repository injected via service binding
        }
    }

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()

        if (runs.isEmpty()) {
            listBuilder.setNoItemsMessage("No runs recorded yet")
        } else {
            runs.take(10).forEach { run ->
                val date = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    .format(Date(run.timestampMs))
                val row = Row.Builder()
                    .setTitle("ET: ${String.format("%.3f", run.et)}s")
                    .addText("Trap: ${run.trapSpeedKph?.let { String.format("%.1f", it) } ?: "—"} km/h · $date")
                    .build()
                listBuilder.addItem(row)
            }
        }

        return ListTemplate.Builder()
            .setHeaderAction(Action.BACK)
            .setTitle("Run History")
            .setSingleList(listBuilder.build())
            .build()
    }

    override fun onStop() {
        super.onStop()
        scope.cancel()
    }
}
