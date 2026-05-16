package com.ravetech.drive.auto

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.AppManager
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import com.ravetech.drive.service.DriveService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val STRIP_TOTAL = 402.336f

class RaceScreen(carContext: CarContext) : Screen(carContext) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var renderJob: Job? = null

    private var surface: android.view.Surface? = null
    private var surfaceWidth = 0
    private var surfaceHeight = 0

    private val bgPaint = Paint().apply { color = Color.BLACK }
    private val stripPaint = Paint().apply { color = Color.DKGRAY }
    private val splitPaint = Paint().apply {
        color = Color.parseColor("#00D4FF")
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val splitTextPaint = Paint().apply {
        color = Color.parseColor("#00D4FF")
        textSize = 22f
        isAntiAlias = true
    }
    private val carPaint = Paint().apply { color = Color.parseColor("#00D4FF") }
    private val ghostPaint = Paint().apply { color = Color.parseColor("#F0A030") }
    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 32f
        isAntiAlias = true
    }

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            surface = surfaceContainer.surface
            surfaceWidth = surfaceContainer.width
            surfaceHeight = surfaceContainer.height
            startRendering()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            renderJob?.cancel()
            surface = null
        }

        override fun onVisibleAreaChanged(visibleArea: android.graphics.Rect) {}
        override fun onStableAreaChanged(stableArea: android.graphics.Rect) {}
    }

    init {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
    }

    private fun startRendering() {
        renderJob = scope.launch(Dispatchers.Default) {
            while (true) {
                drawFrame()
                delay(50)
            }
        }
    }

    private fun drawFrame() {
        val surf = surface ?: return
        val telemetry = DriveService.telemetry.value
        val ghostProgress = 0.0  // Would be GhostCar.ghostProgress.value in full impl

        try {
            val canvas: Canvas = surf.lockCanvas(null) ?: return

            val w = surfaceWidth.toFloat()
            val h = surfaceHeight.toFloat()
            val stripLeft = w * 0.35f
            val stripRight = w * 0.65f
            val stripMid = (stripLeft + stripRight) / 2

            // Background
            canvas.drawRect(0f, 0f, w, h, bgPaint)

            // Strip
            canvas.drawRect(stripLeft, 0f, stripRight, h, stripPaint)

            // Split lines
            val splitPositions = listOf(
                Pair("60ft", 0.9545f),
                Pair("330ft", 0.750f),
                Pair("660ft", 0.500f),
                Pair("1000ft", 0.243f),
                Pair("Finish", 0.0f)
            )

            splitPositions.forEach { (label, pct) ->
                val y = h * pct
                canvas.drawLine(stripLeft - 20, y, stripRight + 20, y, splitPaint)
                canvas.drawText(label, stripLeft - 80, y + 8, splitTextPaint)
            }

            // Your car (cyan, left lane)
            val carProgress = (telemetry.distanceM / STRIP_TOTAL).coerceIn(0.0, 1.0)
            val carY = h * (1.0f - carProgress.toFloat())
            canvas.drawRect(
                RectF(stripLeft + 4, carY - 16, stripMid - 4, carY),
                carPaint
            )

            // Ghost car (amber, right lane)
            val ghostY = h * (1.0f - ghostProgress.toFloat())
            canvas.drawRect(
                RectF(stripMid + 4, ghostY - 16, stripRight - 4, ghostY),
                ghostPaint
            )

            // ET and speed overlay
            val et = telemetry.elapsedS
            canvas.drawText(
                "${String.format("%.3f", et)}s  ${telemetry.speedKph.toInt()} km/h",
                16f, 48f, textPaint
            )

            surf.unlockCanvasAndPost(canvas)
        } catch (_: Exception) {}
    }

    override fun onGetTemplate(): Template {
        val raceAction = Action.Builder()
            .setTitle("Race Mode")
            .setOnClickListener { invalidate() }
            .build()

        val historyAction = Action.Builder()
            .setTitle("History")
            .setOnClickListener { screenManager.push(HistoryScreen(carContext)) }
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(raceAction)
            .addAction(historyAction)
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(actionStrip)
            .build()
    }

    override fun onStop() {
        super.onStop()
        renderJob?.cancel()
        scope.cancel()
    }
}
