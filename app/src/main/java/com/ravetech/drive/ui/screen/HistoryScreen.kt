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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import com.ravetech.drive.ui.theme.TextMuted
import com.ravetech.drive.ui.theme.TextPrimary
import com.ravetech.drive.viewmodel.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val runs by viewModel.runs.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HISTORY",
                color = Amber,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Text(
                text = "${runs.size} runs",
                color = TextMuted,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        // Sort chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SortChip("Newest", sortOption == "newest") { viewModel.sort("newest") }
            SortChip("Fastest", sortOption == "fastest") { viewModel.sort("fastest") }
            SortChip("Trap", sortOption == "trap") { viewModel.sort("trap") }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(runs, key = { it.id }) { run ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            viewModel.deleteRun(run)
                            true
                        } else false
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(com.ravetech.drive.ui.theme.BgCard, RoundedCornerShape(8.dp))
                                .padding(end = 16.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text("Delete", color = com.ravetech.drive.ui.theme.TextPrimary, fontSize = 14.sp)
                        }
                    }
                ) {
                    RunCard(run)
                }
            }
        }
    }
}

@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                if (selected) Amber.copy(alpha = 0.15f) else BgCard,
                RoundedCornerShape(4.dp)
            )
            .border(1.dp, if (selected) Amber else BorderDim, RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, color = if (selected) Amber else TextMuted, fontSize = 12.sp)
    }
}

@Composable
fun RunCard(run: RaceRun) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(8.dp))
            .border(1.dp, BorderDim, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ET ${String.format("%.3f", run.et)}s",
                color = Cyan,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = run.trapSpeedKph?.let { "${it.toInt()} km/h trap" } ?: "",
                color = Amber,
                fontSize = 14.sp
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            run.split60ft?.let { SmallStat("60ft", String.format("%.3f", it)) }
            run.split330ft?.let { SmallStat("330ft", String.format("%.3f", it)) }
            run.split660ft?.let { SmallStat("660ft", String.format("%.3f", it)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
                .format(Date(run.timestampMs)),
            color = TextMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SmallStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = TextMuted, fontSize = 9.sp)
        Text(
            value,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}
