package com.example.wvbucking.ui.game

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wvbucking.model.LogScoringResult
import com.example.wvbucking.viewmodel.GameViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScorecardScreen(
    viewModel: GameViewModel,
    onPlayAgain: () -> Unit
) {
    val results by viewModel.allResults.collectAsState()

    val totalPlayer  = results.sumOf { it.playerValue }
    val totalOptimal = results.sumOf { it.optimalValue }
    val overallPct   = if (totalOptimal > 0) totalPlayer.toDouble() / totalOptimal * 100.0 else 100.0

    Scaffold(
        topBar = { TopAppBar(title = { Text("Final Scorecard") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Overall banner
            item {
                Spacer(modifier = Modifier.height(4.dp))
                OverallBanner(totalPlayer, totalOptimal, overallPct)
            }

            // Per-log rows
            itemsIndexed(results) { idx, result ->
                LogRow(logNumber = idx + 1, result = result)
            }

            // Play again
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.startNewGame()
                        onPlayAgain()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Play Again", fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun OverallBanner(totalPlayer: Int, totalOptimal: Int, pct: Double) {
    val color = when {
        pct >= 95 -> Color(0xFF2E7D32)
        pct >= 80 -> Color(0xFF1565C0)
        pct >= 60 -> Color(0xFFF9A825)
        else      -> Color(0xFFC62828)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Overall Efficiency", color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text(
                String.format(Locale.US, "%.1f%%", pct),
                fontSize = 56.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Text(
                when {
                    pct >= 95 -> "Outstanding! You're a master bucker."
                    pct >= 80 -> "Good work — room for improvement."
                    pct >= 60 -> "Fair — study those defect patterns."
                    else      -> "Keep practicing!"
                },
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your Total", color = Color.White.copy(0.8f), style = MaterialTheme.typography.labelSmall)
                    Text("$${totalPlayer}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Optimal Total", color = Color.White.copy(0.8f), style = MaterialTheme.typography.labelSmall)
                    Text("$${totalOptimal}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Left on Table", color = Color.White.copy(0.8f), style = MaterialTheme.typography.labelSmall)
                    Text("$${totalOptimal - totalPlayer}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun LogRow(logNumber: Int, result: LogScoringResult) {
    val pct = result.scorePercent
    val indicatorColor = when {
        pct >= 95 -> Color(0xFF2E7D32)
        pct >= 80 -> Color(0xFF1565C0)
        pct >= 60 -> Color(0xFFF9A825)
        else      -> Color(0xFFC62828)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Log number badge
            Surface(
                shape = MaterialTheme.shapes.small,
                color = indicatorColor,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "$logNumber",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text("Log $logNumber", fontWeight = FontWeight.Bold)
                Text(
                    "Your: $${result.playerValue}  |  Optimal: $${result.optimalValue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                String.format(Locale.US, "%.1f%%", pct),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = indicatorColor
            )
        }
    }
}
