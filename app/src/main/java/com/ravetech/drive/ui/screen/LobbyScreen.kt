package com.ravetech.drive.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.ravetech.drive.viewmodel.LobbyViewModel

@Composable
fun LobbyScreen(
    onRaceStart: (roomCode: String, isHost: Boolean) -> Unit,
    viewModel: LobbyViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "MULTIPLAYER",
            color = Amber,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        if (!uiState.isInRoom) {
            // Create room
            Button(
                onClick = { viewModel.createRoom() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan)
            ) {
                Text("Create Room", color = BgPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Text("— or —", color = TextMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

            // Join room
            OutlinedTextField(
                value = uiState.joinCode,
                onValueChange = { viewModel.updateJoinCode(it.uppercase().take(4)) },
                label = { Text("4-character room code", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Amber,
                    unfocusedBorderColor = BorderDim,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Amber
                )
            )
            Button(
                onClick = { viewModel.joinRoom() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber),
                enabled = uiState.joinCode.length == 4
            ) {
                Text("Join Room", color = BgPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        } else {
            // In room — show code and status
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgCard, RoundedCornerShape(12.dp))
                    .border(1.dp, if (uiState.isHost) Cyan else Amber, RoundedCornerShape(12.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (uiState.isHost) "YOUR ROOM CODE" else "JOINED ROOM",
                    color = TextMuted,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = uiState.roomCode,
                    color = if (uiState.isHost) Cyan else Amber,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                val statusText = when (uiState.roomStatus) {
                    "waiting" -> if (uiState.isHost) "Waiting for opponent…" else "Connected! Waiting for host…"
                    "racing" -> "Race starting!"
                    "finished" -> "Race finished"
                    else -> "—"
                }
                val statusColor = when (uiState.roomStatus) {
                    "waiting" -> TextMuted
                    "racing" -> Green
                    else -> TextPrimary
                }
                Text(statusText, color = statusColor, fontSize = 14.sp)
            }

            // Start Race button (host only, when opponent connected)
            if (uiState.isHost && uiState.opponentConnected) {
                Button(
                    onClick = { onRaceStart(uiState.roomCode, true) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green)
                ) {
                    Text(
                        "START RACE",
                        color = BgPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 3.sp
                    )
                }
            } else if (!uiState.isHost && uiState.roomStatus == "racing") {
                Button(
                    onClick = { onRaceStart(uiState.roomCode, false) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green)
                ) {
                    Text("RACE!", color = BgPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }

            uiState.error?.let { error ->
                Text(error, color = Color(0xFFFF4444), fontSize = 13.sp)
            }
        }
    }
}
