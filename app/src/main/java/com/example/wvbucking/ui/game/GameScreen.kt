package com.example.wvbucking.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.viewmodel.GameViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onShowResult: () -> Unit
) {
    val log        by viewModel.currentLog.collectAsState()
    val playerCuts by viewModel.playerCuts.collectAsState()
    val logIndex   by viewModel.logIndex.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Log ${logIndex + 1} of ${GameViewModel.TOTAL_LOGS}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = {
                        viewModel.scoreCurrentLog()
                        onShowResult()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp),
                    enabled = log != null
                ) {
                    Text("Score This Log", fontSize = 16.sp)
                }
            }
        }
    ) { padding ->
        if (log == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val currentLog = log!!

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // ── Species / dimensions header ────────────────────────────────
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        currentLog.species.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${currentLog.lengthFt.toInt()}' log  |  " +
                        "${currentLog.buttDiamIn.toInt()}\" → ${currentLog.topDiamIn.toInt()}\"",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Tap log to add cut  •  Swipe cut left/right to reposition  •  Tap × to remove",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Interactive log canvas ─────────────────────────────────────
            LogCanvas(
                log      = currentLog,
                playerCuts = playerCuts,
                onAddCut  = { ft -> viewModel.addCut(ft) },
                onMoveCut = { old, new -> viewModel.moveCut(old, new) },
                modifier  = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(180.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // ── Cut chips — tap × to remove ───────────────────────────────
            if (playerCuts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Cuts:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    playerCuts.forEach { cut ->
                        InputChip(
                            selected = false,
                            onClick = { viewModel.removeCut(cut) },
                            label = { Text("${cut.toInt()}'") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove cut at ${cut.toInt()}'",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Defect legend ──────────────────────────────────────────────
            if (currentLog.defects.isNotEmpty()) {
                Text(
                    "Defects",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                currentLog.defects.forEach { defect ->
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(12.dp),
                            color = Color(defect.type.colorArgb),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {}
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "${defect.type.label}  " +
                            "${defect.startFt.toInt()}'–${defect.endFt.toInt()}'  " +
                            "(Face ${defect.facesAffected.map { it + 1 }.joinToString()})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun LogCanvas(
    log: GameLog,
    playerCuts: List<Double>,
    onAddCut: (Double) -> Unit,
    onMoveCut: (oldFt: Double, newFt: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasWidthPx by remember { mutableStateOf(0f) }
    var draggingCutFt by remember { mutableStateOf<Double?>(null) }
    var draggingX     by remember { mutableStateOf(0f) }

    val latestCuts by rememberUpdatedState(playerCuts)
    val latestLog  by rememberUpdatedState(log)

    val woodColor    = Color(0xFF8D6E63)
    val cutColor     = Color(0xFFE53935)
    val dragColor    = Color(0xFFFFA726)
    val defectColors = remember(log) { log.defects.map { Color(it.type.colorArgb) } }

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasWidthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                val hitSlop = 44f   // px radius to "hit" an existing cut marker

                awaitEachGesture {
                    val down  = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    val w     = canvasWidthPx
                    if (w == 0f) return@awaitEachGesture

                    val l    = latestLog
                    val cuts = latestCuts

                    val nearest = cuts.minByOrNull {
                        abs((it / l.lengthFt * w).toFloat() - downX)
                    }
                    val nearestDist = nearest
                        ?.let { abs((it / l.lengthFt * w).toFloat() - downX) }
                        ?: Float.MAX_VALUE

                    if (nearest != null && nearestDist < hitSlop) {
                        // ── Drag an existing cut to reposition it ──────────
                        draggingCutFt = nearest
                        draggingX     = downX

                        // Track every pointer event directly — no touch-slop delay,
                        // so the cut follows the finger from the first pixel.
                        var lastX = downX
                        loop@ while (true) {
                            val event  = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break@loop
                            change.consume()
                            if (!change.pressed) {
                                lastX = change.position.x
                                break@loop
                            }
                            lastX     = change.position.x.coerceIn(0f, w)
                            draggingX = lastX
                        }

                        draggingCutFt = null
                        val finalFt = (lastX / w) * l.lengthFt
                        // Only commit if the cut actually moved (> 0.3 ft ≈ 3.6")
                        if (abs(finalFt - nearest) > 0.3) {
                            onMoveCut(nearest, finalFt)
                        }

                    } else {
                        // ── Tap empty space to add a cut ───────────────────
                        var moved = false
                        while (true) {
                            val event  = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            change.consume()
                            if (!change.pressed) {
                                if (!moved) onAddCut((downX / w) * l.lengthFt)
                                break
                            }
                            if (abs(change.position.x - downX) > 20f) moved = true
                        }
                    }
                }
            }
    ) {
        canvasWidthPx = size.width
        val w = size.width
        val h = size.height
        val mid    = h / 2f
        val maxHalfH = h * 0.42f

        fun diam2Half(d: Double) = (d / log.buttDiamIn * maxHalfH).toFloat()

        // Log body
        val logPath = Path().apply {
            moveTo(0f, mid - diam2Half(log.buttDiamIn))
            lineTo(w,  mid - diam2Half(log.topDiamIn))
            lineTo(w,  mid + diam2Half(log.topDiamIn))
            lineTo(0f, mid + diam2Half(log.buttDiamIn))
            close()
        }
        drawPath(logPath, color = woodColor)
        drawPath(logPath, color = Color(0xFF5D4037), style = Stroke(width = 2f))

        // Defect bands
        log.defects.forEachIndexed { idx, defect ->
            val x0 = (defect.startFt / log.lengthFt * w).toFloat()
            val x1 = (defect.endFt   / log.lengthFt * w).toFloat()
            val sH = diam2Half(log.diameterAt(defect.startFt)) * 0.9f
            val eH = diam2Half(log.diameterAt(defect.endFt))   * 0.9f
            val defPath = Path().apply {
                moveTo(x0, mid - sH); lineTo(x1, mid - eH)
                lineTo(x1, mid + eH); lineTo(x0, mid + sH)
                close()
            }
            drawPath(defPath, color = defectColors[idx].copy(alpha = 0.65f))
        }

        // Cut lines — active drag uses live draggingX
        val beingDragged = draggingCutFt
        for (cut in playerCuts) {
            val isDragging = beingDragged != null && abs(cut - beingDragged) < 0.4
            val x     = if (isDragging) draggingX else (cut / log.lengthFt * w).toFloat()
            val color = if (isDragging) dragColor  else cutColor

            drawLine(color, Offset(x, 0f), Offset(x, h), strokeWidth = 5f)
            // Handle circle
            drawCircle(color = color, radius = 10f, center = Offset(x, mid))
            // Grip arrows to hint draggability
            drawLine(Color.White, Offset(x - 14f, mid), Offset(x - 5f,  mid), strokeWidth = 2.5f)
            drawLine(Color.White, Offset(x +  5f, mid), Offset(x + 14f, mid), strokeWidth = 2.5f)
        }

        // Foot-mark ticks every 8 ft
        var markerFt = 8.0
        while (markerFt < log.lengthFt) {
            val x = (markerFt / log.lengthFt * w).toFloat()
            drawLine(
                Color.White.copy(alpha = 0.6f),
                Offset(x, mid - 6f), Offset(x, mid + 6f),
                strokeWidth = 1.5f
            )
            markerFt += 8.0
        }
    }
}

