package com.ravetech.drive.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ravetech.drive.R
import com.ravetech.drive.data.bluetooth.ConnectionState
import com.ravetech.drive.data.bluetooth.DraggySource
import com.ravetech.drive.data.local.RunDao
import com.ravetech.drive.data.local.RunEntity
import com.ravetech.drive.data.remote.FirebaseRaceService
import com.ravetech.drive.data.remote.FirebaseRunService
import com.ravetech.drive.domain.GhostCar
import com.ravetech.drive.domain.QuarterMileTracker
import com.ravetech.drive.domain.RaceCommentator
import com.ravetech.drive.domain.TelemetryAggregator
import com.ravetech.drive.domain.model.DraggyFrame
import com.ravetech.drive.domain.model.LiveTelemetry
import com.ravetech.drive.domain.model.RaceRun
import com.ravetech.drive.domain.model.RunEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DriveService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "drive_channel"

        // Shared state — accessed by ViewModels via Hilt
        private val _telemetry = MutableStateFlow(LiveTelemetry())
        val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

        private val _runEvents = MutableSharedFlow<RunEvent>(extraBufferCapacity = 16)
        val runEvents: SharedFlow<RunEvent> = _runEvents.asSharedFlow()

        private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

        private val _personalBest = MutableStateFlow<RaceRun?>(null)
        val personalBest: StateFlow<RaceRun?> = _personalBest.asStateFlow()
    }

    @Inject lateinit var draggySource: DraggySource
    @Inject lateinit var quarterMileTracker: QuarterMileTracker
    @Inject lateinit var telemetryAggregator: TelemetryAggregator
    @Inject lateinit var ghostCar: GhostCar
    @Inject lateinit var raceCommentator: RaceCommentator
    @Inject lateinit var runDao: RunDao
    @Inject lateinit var firebaseRunService: FirebaseRunService
    @Inject lateinit var firebaseRaceService: FirebaseRaceService

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var streamJob: Job? = null
    private var trackerJob: Job? = null

    private var liveRoomCode: String? = null
    private var isHost: Boolean = false

    inner class LocalBinder : Binder() {
        fun getService(): DriveService = this@DriveService
    }

    private val binder = LocalBinder()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        observePersonalBest()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        raceCommentator.shutdown()
    }

    fun connect(device: BluetoothDevice) {
        streamJob?.cancel()
        trackerJob?.cancel()

        streamJob = serviceScope.launch {
            draggySource.connectionState.collect { state ->
                _connectionState.value = state
            }
        }

        val frameFlow = draggySource.stream(device)

        serviceScope.launch {
            frameFlow.collect { frame ->
                telemetryAggregator.update(frame)
                _telemetry.value = telemetryAggregator.telemetry.value

                // Push to Firebase if in a live race
                liveRoomCode?.let { code ->
                    val progress = (_telemetry.value.distanceM / 402.336).coerceIn(0.0, 1.0)
                    firebaseRaceService.pushPosition(code, isHost, progress, _telemetry.value.speedKph)
                }

                ghostCar.startReplay()
            }
        }

        trackerJob = serviceScope.launch {
            quarterMileTracker.track(frameFlow).collect { event ->
                when (event) {
                    is RunEvent.LaunchDetected -> {
                        telemetryAggregator.onLaunch()
                        ghostCar.startReplay()
                        raceCommentator.announceSplit("Launch", 0.0)
                    }
                    is RunEvent.SplitUpdate -> {
                        announceSplitIfNew(event)
                    }
                    is RunEvent.RunComplete -> {
                        handleRunComplete(event.run)
                    }
                    is RunEvent.RunAborted -> {
                        telemetryAggregator.reset()
                        ghostCar.stopReplay()
                    }
                }
                _runEvents.tryEmit(event)
            }
        }
    }

    fun disconnect() {
        draggySource.disconnect()
        streamJob?.cancel()
        trackerJob?.cancel()
    }

    fun startLiveRace(roomCode: String, host: Boolean) {
        liveRoomCode = roomCode
        isHost = host
    }

    fun stopLiveRace() {
        liveRoomCode = null
    }

    private fun announceSplitIfNew(event: RunEvent.SplitUpdate) {
        val splits = event.splits
        // Announce each newly crossed split
        mapOf(
            "60ft" to "60 foot",
            "330ft" to "330 foot",
            "660ft" to "660 foot",
            "1000ft" to "1000 foot"
        ).forEach { (key, label) ->
            splits[key]?.let { time ->
                raceCommentator.announceSplit(label, time)
            }
        }
    }

    private suspend fun handleRunComplete(run: RaceRun) {
        ghostCar.stopReplay()
        ghostCar.computeDeltaAt660ft(run.split660ft)

        // Save to Room
        runDao.insertRun(
            RunEntity(
                id = run.id,
                userId = run.userId,
                et = run.et,
                trapSpeedKph = run.trapSpeedKph,
                split60ft = run.split60ft,
                split330ft = run.split330ft,
                split660ft = run.split660ft,
                split1000ft = run.split1000ft,
                time0to60 = run.time0to60,
                time0to100 = run.time0to100,
                time0to160 = run.time0to160,
                time0to200 = run.time0to200,
                timestampMs = run.timestampMs
            )
        )

        // AI commentary
        raceCommentator.announceRunComplete(run, _personalBest.value)
    }

    private fun observePersonalBest() {
        serviceScope.launch {
            runDao.getPersonalBest().collect { entity ->
                _personalBest.value = entity?.let {
                    RaceRun(
                        id = it.id,
                        userId = it.userId,
                        et = it.et,
                        trapSpeedKph = it.trapSpeedKph,
                        split60ft = it.split60ft,
                        split330ft = it.split330ft,
                        split660ft = it.split660ft,
                        split1000ft = it.split1000ft,
                        time0to60 = it.time0to60,
                        time0to100 = it.time0to100,
                        time0to160 = it.time0to160,
                        time0to200 = it.time0to200,
                        timestampMs = it.timestampMs
                    )
                }
                ghostCar.loadPersonalBest(_personalBest.value)
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
    }
}
