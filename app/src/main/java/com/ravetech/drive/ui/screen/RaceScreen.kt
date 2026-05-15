package com.ravetech.drive.ui.screen

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ravetech.drive.domain.model.LiveTelemetry
import com.ravetech.drive.domain.model.RaceRun
import com.ravetech.drive.ui.theme.Amber
import com.ravetech.drive.ui.theme.BgCard
import com.ravetech.drive.ui.theme.BgPrimary
import com.ravetech.drive.ui.theme.BgSurface
import com.ravetech.drive.ui.theme.BorderDim
import com.ravetech.drive.ui.theme.Cyan
import com.ravetech.drive.ui.theme.Green
import com.ravetech.drive.ui.theme.Purple
import com.ravetech.drive.ui.theme.TextMuted
import com.ravetech.drive.ui.theme.TextPrimary
import com.ravetech.drive.viewmodel.RaceViewModel

private val SPLIT_POSITIONS = listOf(
    Triple("60ft", 18.288, 0.9545),
    Triple("330ft", 100.584, 0.750),
    Triple("660ft", 201.168, 0.500),
    Triple("1000ft", 304.8, 0.243),
    Triple("Finish", 402.336, 0.0)
)

@Composable
fun RaceScreen(
    viewModel: RaceViewModel = hiltViewModel()
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val ghostProgress by viewModel.ghostProgress.collectAsStateWithLifecycle()
    val ghostEnabled by viewModel.ghostEnabled.collectAsStateWithLifecycle()
    val ghostDelta by viewModel.ghostDelta.collectAsStateWithLifecycle()
    val personalBest by viewModel.personalBest.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val locationLabel by viewModel.locationLabel.collectAsStateWithLifecycle()
    val commentaryText by viewModel.commentaryText.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        // Top tabs row
        TopTabsRow(
            selectedTab = selectedTab,
            ghostEnabled = ghostEnabled,
            locationLabel = locationLabel,
            onTabSelected = { viewModel.selectTab(it) },
            onGhostToggle = { viewModel.toggleGhost() }
        )

        // Main content: 40/60 split
        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f, fill = false)
        ) {
            // Left panel — strip canvas (40%)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.4f)
                    .background(BgSurface)
            ) {
                if (selectedTab == RaceTab.RACE) {
                    StripCanvas(
                        telemetry = telemetry,
                        ghostProgress = if (ghostEnabled) ghostProgress else -1.0,
                        personalBest = personalBest,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    RoadModePanel(telemetry = telemetry, modifier = Modifier.fillMaxSize())
                }
            }

            // Right panel — data (60%)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.6f)
                    .background(BgPrimary)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedTab == RaceTab.RACE) {
                    RaceDataPanel(
                        telemetry = telemetry,
                        ghostDelta = ghostDelta,
                        commentaryText = commentaryText,
                        onSimulate = { viewModel.simulateRun() },
                        onReset = { viewModel.resetRun() }
                    )
                } else {
                    RoadDataPanel(telemetry = telemetry)
                }
            }
        }
    }
}

enum class RaceTab { RACE, ROAD }

@Composable
private fun TopTabsRow(
    selectedTab: RaceTab,
    ghostEnabled: Boolean,
    locationLabel: String,
    onTabSelected: (RaceTab) -> Unit,
    onGhostToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgSurface)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // RACE tab
        TabButton(
            label = "RACE",
            selected = selectedTab == RaceTab.RACE,
            onClick = { onTabSelected(RaceTab.RACE) }
        )
        Spacer(Modifier.width(8.dp))
        // ROAD tab
        TabButton(
            label = "ROAD",
            selected = selectedTab == RaceTab.ROAD,
            onClick = { onTabSelected(RaceTab.ROAD) }
        )
        Spacer(Modifier.width(12.dp))
        // Ghost toggle
        Text("Ghost:", color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.width(4.dp))
        Switch(
            checked = ghostEnabled,
            onCheckedChange = { onGhostToggle() },
            modifier = Modifier.height(24.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Amber,
                checkedTrackColor = Amber.copy(alpha = 0.3f),
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = BorderDim
            )
        )

        Spacer(Modifier.weight(1f))

        // Location label
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Green)
            )
            Spacer(Modifier.width(4.dp))
            Text(locationLabel, color = Green, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                if (selected) Cyan.copy(alpha = 0.15f) else Color.Transparent,
                RoundedCornerShape(4.dp)
            )
            .border(
                1.dp,
                if (selected) Cyan else BorderDim,
                RoundedCornerShape(4.dp)
            )
            .clip(RoundedCornerShape(4.dp))
            .then(Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
    ) {
        Text(
            text = label,
            color = if (selected) Cyan else TextMuted,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun StripCanvas(
    telemetry: LiveTelemetry,
    ghostProgress: Double,
    personalBest: RaceRun?,
    modifier: Modifier = Modifier
) {
    val carProgress = (telemetry.distanceM / 402.336).coerceIn(0.0, 1.0).toFloat()
    val ghostPct = ghostProgress.coerceIn(0.0, 1.0).toFloat()

    val cyanColor = Cyan
    val amberColor = Amber
    val greenColor = Green
    val bgCardColor = BgCard
    val borderColor = BorderDim
    val textMutedColor = TextMuted
    val textPrimaryColor = TextPrimary

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val w = size.width
            val h = size.height
            val stripWidth = w * 0.55f
            val stripLeft = (w - stripWidth) / 2f
            val stripRight = stripLeft + stripWidth
            val midX = w / 2f
            val laneWidth = stripWidth / 2f - 4f

            // Background
            drawRect(color = BgPrimary, size = size)

            // Strip background
            drawRect(
                color = Color(0xFF1A1F2A),
                topLeft = Offset(stripLeft, 0f),
                size = Size(stripWidth, h)
            )

            // Dashed center line
            drawLine(
                color = borderColor,
                start = Offset(midX, 0f),
                end = Offset(midX, h),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
            )

            // Split lines + labels + split times
            val splitTimes = mapOf(
                "60ft" to telemetry.split60ft,
                "330ft" to telemetry.split330ft,
                "660ft" to telemetry.split660ft,
                "1000ft" to telemetry.split1000ft,
                "Finish" to telemetry.split1320ft
            )
            // Draw split lines in DrawScope
            SPLIT_POSITIONS.forEach { (label, _, pct) ->
                val y = (h * pct).toFloat()
                drawLine(
                    color = cyanColor,
                    start = Offset(stripLeft - 8f, y),
                    end = Offset(stripRight + 8f, y),
                    strokeWidth = if (label == "Finish") 2f else 1f
                )
            }
            // Draw text labels + split times via nativeCanvas
            drawIntoCanvas { canvas ->
                val labelPaint = Paint().apply {
                    color = cyanColor.copy(alpha = 0.7f).toArgb()
                    textSize = 24f
                    typeface = Typeface.MONOSPACE
                    isAntiAlias = true
                }
                val timePaint = Paint().apply {
                    color = cyanColor.toArgb()
                    textSize = 24f
                    typeface = Typeface.MONOSPACE
                    isAntiAlias = true
                    textAlign = Paint.Align.RIGHT
                }
                SPLIT_POSITIONS.forEach { (label, _, pct) ->
                    val y = (h * pct).toFloat()
                    // label on the left of strip
                    canvas.nativeCanvas.drawText(label, 4f, y - 4f, labelPaint)
                    // time on the right of strip (if split has fired)
                    splitTimes[label]?.let { t ->
                        canvas.nativeCanvas.drawText(
                            String.format("%.3fs", t),
                            w - 4f,
                            y - 4f,
                            timePaint
                        )
                    }
                }
            }

            // Red launch zone at bottom
            if (carProgress < 0.05f) {
                drawRect(
                    color = Color(0xFFFF2222).copy(alpha = 0.25f),
                    topLeft = Offset(stripLeft, h * 0.96f),
                    size = Size(stripWidth, h * 0.04f)
                )
            }

            // Your car (cyan, left lane)
            val carY = h * (1f - carProgress)
            drawRect(
                color = cyanColor,
                topLeft = Offset(stripLeft + 2f, carY - 20f),
                size = Size(laneWidth, 18f)
            )

            // Ghost car (amber, right lane) — only if ghostProgress >= 0
            if (ghostProgress >= 0.0) {
                val ghostY = h * (1f - ghostPct)
                drawRect(
                    color = amberColor,
                    topLeft = Offset(midX + 2f, ghostY - 20f),
                    size = Size(laneWidth, 18f)
                )
            }
        }

        // Legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Green))
                Spacer(Modifier.width(3.dp))
                Text("Draggy · 10Hz GPS", color = Green, fontSize = 9.sp)
            }
            personalBest?.let { pb ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("◆", color = Amber, fontSize = 9.sp)
                    Spacer(Modifier.width(3.dp))
                    Text("Ghost · PB ${String.format("%.3f", pb.et)}s", color = Amber, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun RaceDataPanel(
    telemetry: LiveTelemetry,
    ghostDelta: Double?,
    commentaryText: String?,
    onSimulate: () -> Unit,
    onReset: () -> Unit
) {
    // Large speed number
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    text = telemetry.speedKph.toInt().toString(),
                    color = TextPrimary,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text("km/h", color = TextMuted, fontSize = 13.sp)
            }

            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = String.format("%.3f", telemetry.elapsedS),
                    color = Cyan,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text("ET", color = TextMuted, fontSize = 10.sp, textAlign = TextAlign.End)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = String.format("%.2f", telemetry.gForce),
                    color = Amber,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text("G-force", color = TextMuted, fontSize = 10.sp, textAlign = TextAlign.End)
            }
        }
    }

    // Split cards row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SplitCard("60ft", telemetry.split60ft, isActive = telemetry.distanceM in 18.0..100.0, modifier = Modifier.weight(1f))
        SplitCard("330ft", telemetry.split330ft, isActive = telemetry.distanceM in 100.0..201.0, modifier = Modifier.weight(1f))
        SplitCard("660ft", telemetry.split660ft, isActive = telemetry.distanceM in 201.0..304.0, modifier = Modifier.weight(1f))
        SplitCard("1000ft", telemetry.split1000ft, isActive = telemetry.distanceM in 304.0..402.0, modifier = Modifier.weight(1f))
        SplitCard("Trap", telemetry.trapSpeedKph?.let { it }, isActive = telemetry.distanceM >= 402.0, modifier = Modifier.weight(1f), isTrapSpeed = true)
    }

    // Benchmark cards row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BenchmarkCard("0-60", telemetry.time0to60, Modifier.weight(1f))
        BenchmarkCard("0-100", telemetry.time0to100, Modifier.weight(1f))
        BenchmarkCard("0-160", telemetry.time0to160, Modifier.weight(1f))
        BenchmarkCard("0-200", telemetry.time0to200, Modifier.weight(1f))
    }

    // vs ghost at 660ft
    ghostDelta?.let { delta ->
        val isAhead = delta < 0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgCard, RoundedCornerShape(6.dp))
                .border(1.dp, BorderDim, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("vs ghost at 660ft", color = TextMuted, fontSize = 12.sp)
            Text(
                text = "${if (isAhead) "+" else ""}${String.format("%.3f", -delta)}s",
                color = if (isAhead) Green else Color(0xFFFF4444),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // Peak speed row
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(6.dp))
            .border(1.dp, BorderDim, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("peak", color = TextMuted, fontSize = 12.sp)
        Text(
            text = "${telemetry.peakSpeedKph.toInt()} km/h",
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }

    // AI commentator card
    commentaryText?.let { text ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Purple.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                .border(1.dp, Purple.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Purple)
                    .padding(top = 4.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = Purple,
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    Spacer(Modifier.weight(1f))

    // Bottom buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSimulate,
            modifier = Modifier.weight(1f).height(40.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BgCard)
        ) {
            Text("Simulate", color = Cyan, fontSize = 12.sp)
        }
        Button(
            onClick = onReset,
            modifier = Modifier.weight(1f).height(40.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BgCard)
        ) {
            Text("Reset", color = TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SplitCard(
    label: String,
    value: Double?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    isTrapSpeed: Boolean = false
) {
    val borderColor = if (isActive) Cyan else BorderDim
    Column(
        modifier = modifier
            .background(BgCard, RoundedCornerShape(6.dp))
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = TextMuted, fontSize = 9.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value?.let {
                if (isTrapSpeed) String.format("%.0f kph", it) else String.format("%.3fs", it)
            } ?: "—",
            color = if (isActive) Cyan else TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}

@Composable
private fun BenchmarkCard(
    label: String,
    value: Double?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(BgCard, RoundedCornerShape(6.dp))
            .border(1.dp, BorderDim, RoundedCornerShape(6.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = TextMuted, fontSize = 9.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value?.let { String.format("%.2fs", it) } ?: "—",
            color = Amber,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}

@Composable
private fun RoadModePanel(telemetry: LiveTelemetry, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = telemetry.speedKph.toInt().toString(),
            color = TextPrimary,
            fontSize = 64.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
        Text("km/h", color = TextMuted, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = String.format("%.2f", telemetry.distanceM / 1000.0) + " km",
            color = Cyan,
            fontSize = 22.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = formatElapsed(telemetry.elapsedS),
            color = TextPrimary,
            fontSize = 20.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}

@Composable
private fun RoadDataPanel(telemetry: LiveTelemetry) {
    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = telemetry.speedKph.toInt().toString(),
            color = TextPrimary,
            fontSize = 80.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
        Text("km/h", color = TextMuted, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        InfoRow("Distance", String.format("%.2f km", telemetry.distanceM / 1000.0))
        InfoRow("Elapsed", formatElapsed(telemetry.elapsedS))
        InfoRow("G-Force", String.format("%.2f G", telemetry.gForce))
        InfoRow("Peak Speed", "${telemetry.peakSpeedKph.toInt()} km/h")
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(6.dp))
            .border(1.dp, BorderDim, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, fontSize = 12.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}

private fun formatElapsed(seconds: Double): String {
    val s = seconds.toInt()
    val ms = ((seconds - s) * 100).toInt()
    return String.format("%d:%02d.%02d", s / 60, s % 60, ms)
}
