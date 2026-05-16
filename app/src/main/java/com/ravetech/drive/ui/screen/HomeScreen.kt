package com.ravetech.drive.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ravetech.drive.data.bluetooth.ConnectionState
import com.ravetech.drive.domain.model.RaceRun
import com.ravetech.drive.service.DriveService
import com.ravetech.drive.ui.theme.Amber
import com.ravetech.drive.ui.theme.BgCard
import com.ravetech.drive.ui.theme.BgPrimary
import com.ravetech.drive.ui.theme.BgSurface
import com.ravetech.drive.ui.theme.BorderDim
import com.ravetech.drive.ui.theme.Cyan
import com.ravetech.drive.ui.theme.Green
import com.ravetech.drive.ui.theme.TextMuted
import com.ravetech.drive.ui.theme.TextPrimary
import com.ravetech.drive.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    onRaceClick: () -> Unit,
    onMultiplayerClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val connectionState by DriveService.connectionState.collectAsStateWithLifecycle()
    val personalBest by DriveService.personalBest.collectAsStateWithLifecycle()
    val recentRuns by viewModel.recentRuns.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Text(
            text = "RaveTech Drive",
            color = Cyan,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        // Connection status card
        ConnectionCard(connectionState)

        // Personal best card
        personalBest?.let { pb ->
            PersonalBestCard(pb)
        }

        // RACE button
        Button(
            onClick = onRaceClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cyan)
        ) {
            Text(
                text = "RACE",
                color = BgPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
        }

        // MULTIPLAYER button
        Button(
            onClick = onMultiplayerClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber)
        ) {
            Text(
                text = "MULTIPLAYER",
                color = BgPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
        }

        // Row for History and Leaderboard
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onHistoryClick,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BgCard)
            ) {
                Text("History", color = TextPrimary, fontSize = 13.sp)
            }
            Button(
                onClick = onLeaderboardClick,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BgCard)
            ) {
                Text("Leaderboard", color = TextPrimary, fontSize = 13.sp)
            }
        }

        // Recent runs
        if (recentRuns.isNotEmpty()) {
            Text("Recent Runs", color = TextMuted, fontSize = 12.sp, letterSpacing = 1.sp)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(recentRuns.take(3)) { run ->
                    RecentRunItem(run)
                }
            }
        }
    }
}

@Composable
private fun ConnectionCard(state: ConnectionState) {
    val (dotColor, label) = when (state) {
        is ConnectionState.Connected -> Pair(Green, "Draggy · Connected")
        is ConnectionState.Connecting -> Pair(Amber, "Draggy · Connecting…")
        is ConnectionState.Disconnected -> Pair(Color(0xFFFF4444), "Draggy · Disconnected")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(8.dp))
            .border(1.dp, BorderDim, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, color = TextPrimary, fontSize = 14.sp)
    }
}

@Composable
private fun PersonalBestCard(pb: RaceRun) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(8.dp))
            .border(1.dp, Cyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text("Personal Best", color = TextMuted, fontSize = 11.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text(
                    text = String.format("%.3f", pb.et),
                    color = Cyan,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("ET (s)", color = TextMuted, fontSize = 11.sp)
            }
            Column {
                Text(
                    text = pb.trapSpeedKph?.let { String.format("%.1f", it) } ?: "—",
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("Trap km/h", color = TextMuted, fontSize = 11.sp)
            }
            pb.split60ft?.let { split ->
                Column {
                    Text(
                        text = String.format("%.3f", split),
                        color = TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("60ft (s)", color = TextMuted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun RecentRunItem(run: RaceRun) {
    val date = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(run.timestampMs))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(6.dp))
            .border(1.dp, BorderDim, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = String.format("%.3f", run.et) + "s",
            color = Cyan,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = run.trapSpeedKph?.let { String.format("%.1f", it) + " km/h" } ?: "",
            color = Amber,
            fontSize = 14.sp
        )
        Text(date, color = TextMuted, fontSize = 12.sp)
    }
}
