package com.example.wvbucking.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wvbucking.logic.BuckingCoach
import com.example.wvbucking.logic.CoachingTip
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.model.LogScoringResult
import com.example.wvbucking.model.LogSegmentResult
import com.example.wvbucking.viewmodel.GameViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogResultScreen(
    viewModel: GameViewModel,
    onNext: () -> Unit,
    isLastLog: Boolean
) {
    val result   by viewModel.currentResult.collectAsState()
    val log      by viewModel.currentLog.collectAsState()
    val logIndex by viewModel.logIndex.collectAsState()

    var showCoachingDialog by remember { mutableStateOf(false) }

    // Pre-compute coaching tips when result is available
    val coachingTips: List<CoachingTip> = remember(result, log) {
        val r = result ?: return@remember emptyList()
        val l = log    ?: return@remember emptyList()
        BuckingCoach.generateTips(l, r)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Log ${logIndex + 1} Result") },
                actions = {
                    if (result != null) {
                        IconButton(onClick = { showCoachingDialog = true }) {
                            Icon(
                                Icons.Default.School,
                                contentDescription = "How to improve",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (result != null) {
                        OutlinedButton(
                            onClick = { showCoachingDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("How Could I Improve?")
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.nextLog()
                            onNext()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(if (isLastLog) "See Final Scorecard" else "Next Log →", fontSize = 16.sp)
                    }
                }
            }
        }
    ) { padding ->
        if (result == null || log == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val r = result!!
        val l = log!!

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                ScoreBanner(r)
            }

            item {
                Text("Your Cuts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                CuttingMapCanvas(log = l, cuts = r.playerCuts, isPlayer = true)
            }

            item {
                Text("Optimal Cuts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                CuttingMapCanvas(log = l, cuts = r.optimalCuts, isPlayer = false)
            }

            item {
                Text("Your Segments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(r.playerSegments) { seg -> SegmentCard(seg) }

            item {
                Text("Optimal Segments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(r.optimalSegments) { seg -> SegmentCard(seg) }

            item { Spacer(modifier = Modifier.height(120.dp)) }
        }
    }

    // ── Coaching Dialog ──────────────────────────────────────────────────────
    if (showCoachingDialog) {
        AlertDialog(
            onDismissRequest = { showCoachingDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("How to Improve", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (coachingTips.isEmpty()) {
                        Text("No suggestions — great job!")
                    } else {
                        coachingTips.forEach { tip ->
                            CoachingTipCard(tip)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCoachingDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun CoachingTipCard(tip: CoachingTip) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            tip.headline,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            tip.detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ScoreBanner(r: LogScoringResult) {
    val pct = r.scorePercent
    val containerColor = when {
        pct >= 95 -> Color(0xFF2E7D32)
        pct >= 80 -> Color(0xFF1565C0)
        pct >= 60 -> Color(0xFFF9A825)
        else      -> Color(0xFFC62828)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                String.format(Locale.US, "%.1f%%", pct),
                fontSize = 48.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Text(efficiencyLabel(pct), color = Color.White, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ValueChip("Your Value", "$${r.playerValue}")
                ValueChip("Optimal",    "$${r.optimalValue}")
                ValueChip("Difference", "$${r.optimalValue - r.playerValue}")
            }
        }
    }
}

@Composable
private fun ValueChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

private fun efficiencyLabel(pct: Double) = when {
    pct >= 95 -> "Excellent!"
    pct >= 80 -> "Good"
    pct >= 60 -> "Fair"
    else      -> "Needs Work"
}

@Composable
private fun CuttingMapCanvas(
    log: GameLog,
    cuts: List<Double>,
    isPlayer: Boolean
) {
    val woodColor = Color(0xFF8D6E63)
    val cutColor  = if (isPlayer) Color(0xFFE53935) else Color(0xFF1565C0)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        val w   = size.width
        val h   = size.height
        val mid = h / 2f
        val maxHalf = h * 0.40f

        fun dToH(d: Double) = (d / log.buttDiamIn * maxHalf).toFloat()

        val path = Path().apply {
            moveTo(0f, mid - dToH(log.buttDiamIn))
            lineTo(w,  mid - dToH(log.topDiamIn))
            lineTo(w,  mid + dToH(log.topDiamIn))
            lineTo(0f, mid + dToH(log.buttDiamIn))
            close()
        }
        drawPath(path, color = woodColor)
        drawPath(path, color = Color(0xFF5D4037), style = Stroke(1.5f))

        for (cut in cuts) {
            val x = (cut / log.lengthFt * w).toFloat()
            drawLine(cutColor, Offset(x, 0f), Offset(x, h), strokeWidth = 3f)
        }
    }
}

@Composable
private fun SegmentCard(seg: LogSegmentResult) {
    val isWaste = seg.nominalLengthFt == 0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        tonalElevation = if (isWaste) 0.dp else 2.dp,
        color = if (isWaste) MaterialTheme.colorScheme.surfaceVariant
                else         MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isWaste) "Pulp / Waste" else "${seg.nominalLengthFt}' log",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    String.format(
                        Locale.US,
                        "%.1f'–%.1f'  |  Ø%.1f\"  |  %d BF  |  %d clear faces",
                        seg.startFt, seg.endFt, seg.scalingDiamIn, seg.boardFeet, seg.clearFaces
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(seg.grade, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(
                    "$${seg.value}",
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
