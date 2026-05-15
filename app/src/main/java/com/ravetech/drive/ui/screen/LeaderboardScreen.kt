package com.ravetech.drive.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.ravetech.drive.domain.model.RaceRun
import com.ravetech.drive.ui.theme.Amber
import com.ravetech.drive.ui.theme.BgCard
import com.ravetech.drive.ui.theme.BgPrimary
import com.ravetech.drive.ui.theme.BorderDim
import com.ravetech.drive.ui.theme.Cyan
import com.ravetech.drive.ui.theme.Green
import com.ravetech.drive.ui.theme.Purple
import com.ravetech.drive.ui.theme.TextMuted
import com.ravetech.drive.ui.theme.TextPrimary
import com.ravetech.drive.viewmodel.LeaderboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(viewModel: LeaderboardViewModel = hiltViewModel()) {
    val runs by viewModel.leaderboard.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgPrimary)
                .padding(16.dp)
        ) {
            Text(
                text = "LEADERBOARD",
                color = Amber,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(4.dp))
            Text("Top 20 all-time", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(runs) { index, run ->
                    val isCurrentUser = run.userId == currentUserId
                    LeaderboardRow(rank = index + 1, run = run, isCurrentUser = isCurrentUser)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, run: RaceRun, isCurrentUser: Boolean) {
    val borderColor = when {
        rank == 1 -> Amber
        isCurrentUser -> Purple
        else -> BorderDim
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(8.dp))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Rank
        Text(
            text = "#$rank",
            color = when (rank) {
                1 -> Amber
                2 -> TextPrimary
                3 -> TextPrimary.copy(alpha = 0.7f)
                else -> TextMuted
            },
            fontSize = if (rank <= 3) 18.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 4.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = run.userId.take(8).let { if (isCurrentUser) "You ($it)" else it },
                color = if (isCurrentUser) Purple else TextPrimary,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                run.split60ft?.let { Text("60ft ${String.format("%.3f", it)}s", color = TextMuted, fontSize = 10.sp) }
                run.split660ft?.let { Text("660ft ${String.format("%.3f", it)}s", color = TextMuted, fontSize = 10.sp) }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${String.format("%.3f", run.et)}s",
                color = Cyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
            run.trapSpeedKph?.let {
                Text("${it.toInt()} km/h", color = Amber, fontSize = 12.sp)
            }
        }
    }
}
