package com.ravetech.drive.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ravetech.drive.ui.theme.Amber
import com.ravetech.drive.ui.theme.BgCard
import com.ravetech.drive.ui.theme.BgPrimary
import com.ravetech.drive.ui.theme.BgSurface
import com.ravetech.drive.ui.theme.BorderDim
import com.ravetech.drive.ui.theme.Cyan
import com.ravetech.drive.ui.theme.Green
import com.ravetech.drive.ui.theme.TextMuted
import com.ravetech.drive.ui.theme.TextPrimary
import com.ravetech.drive.viewmodel.LiveRaceViewModel

@Composable
fun LiveRaceScreen(
    roomCode: String,
    isHost: Boolean,
    viewModel: LiveRaceViewModel = hiltViewModel()
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val opponentPosition by viewModel.opponentPosition.collectAsStateWithLifecycle()
    val isFinished by viewModel.isFinished.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Strip canvas
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.4f)
                    .background(BgSurface)
            ) {
                StripCanvas(
                    telemetry = telemetry,
                    ghostProgress = opponentPosition?.progress ?: -1.0,
                    personalBest = null,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Data panel
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.6f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "LIVE RACE",
                    color = Green,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                // Your speed
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgCard, RoundedCornerShape(8.dp))
                        .border(1.dp, Cyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text("YOU", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp)
                    Text(
                        text = "${telemetry.speedKph.toInt()} km/h",
                        color = TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Text(
                        text = "ET: ${String.format("%.3f", telemetry.elapsedS)}s",
                        color = Cyan,
                        fontSize = 16.sp
                    )
                }

                // Opponent speed
                opponentPosition?.let { opp ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgCard, RoundedCornerShape(8.dp))
                            .border(1.dp, Amber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text("OPPONENT", color = Amber, fontSize = 11.sp, letterSpacing = 2.sp)
                        Text(
                            text = "${opp.speedKph.toInt()} km/h",
                            color = TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = "${String.format("%.1f", opp.progress * 100)}%",
                            color = Amber,
                            fontSize = 14.sp
                        )
                    }
                }

                // Split cards
                val splits = listOf(
                    "60ft" to telemetry.split60ft,
                    "330ft" to telemetry.split330ft,
                    "660ft" to telemetry.split660ft
                )
                splits.forEach { (label, time) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, color = TextMuted, fontSize = 12.sp)
                        Text(
                            text = time?.let { String.format("%.3f", it) } ?: "—",
                            color = if (time != null) Cyan else TextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // FINISH overlay
        if (isFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgPrimary.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "FINISH",
                        color = Green,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 8.sp
                    )
                    Text(
                        text = "ET: ${String.format("%.3f", telemetry.split1320ft ?: telemetry.elapsedS)}s",
                        color = Cyan,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Trap: ${String.format("%.1f", telemetry.trapSpeedKph ?: telemetry.speedKph)} km/h",
                        color = Amber,
                        fontSize = 22.sp
                    )
                }
            }
        }
    }
}
