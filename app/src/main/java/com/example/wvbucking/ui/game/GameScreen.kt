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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.viewmodel.GameViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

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
                    .height(240.dp)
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
    val textMeasurer = rememberTextMeasurer()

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

        // ── Zone layout ──────────────────────────────────────────────
        val diagH      = h * 0.17f          // top: diameter labels & cut-position labels
        val logTop     = diagH
        val logBot     = h * 0.79f
        val logMid     = (logTop + logBot) / 2f
        val logHalfMax = (logBot - logTop) * 0.45f
        val rulerY     = logBot + (h - logBot) * 0.38f

        fun diam2Half(d: Double) = (d / log.buttDiamIn * logHalfMax).toFloat()

        // ── Log body ─────────────────────────────────────────────────
        val logPath = Path().apply {
            moveTo(0f, logMid - diam2Half(log.buttDiamIn))
            lineTo(w,  logMid - diam2Half(log.topDiamIn))
            lineTo(w,  logMid + diam2Half(log.topDiamIn))
            lineTo(0f, logMid + diam2Half(log.buttDiamIn))
            close()
        }
        drawPath(logPath, color = woodColor)
        drawPath(logPath, color = Color(0xFF5D4037), style = Stroke(width = 2f))

        // ── Defect bands ─────────────────────────────────────────────
        log.defects.forEachIndexed { idx, defect ->
            val x0 = (defect.startFt / log.lengthFt * w).toFloat()
            val x1 = (defect.endFt   / log.lengthFt * w).toFloat()
            val sH = diam2Half(log.diameterAt(defect.startFt)) * 0.9f
            val eH = diam2Half(log.diameterAt(defect.endFt))   * 0.9f
            val defPath = Path().apply {
                moveTo(x0, logMid - sH); lineTo(x1, logMid - eH)
                lineTo(x1, logMid + eH); lineTo(x0, logMid + sH)
                close()
            }
            drawPath(defPath, color = defectColors[idx].copy(alpha = 0.65f))
        }

        // ── Diameter callouts ────────────────────────────────────────
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
        val diamPositions = buildList<Double> {
            add(0.0)
            var ft = 8.0
            while (ft < log.lengthFt - 2.0) { add(ft); ft += 8.0 }
            if (last() < log.lengthFt - 0.5) add(log.lengthFt)
        }
        for (posFt in diamPositions) {
            val x       = (posFt / log.lengthFt * w).toFloat().coerceIn(2f, w - 2f)
            val diam    = log.diameterAt(posFt)
            val topSurf = logMid - diam2Half(diam)
            drawLine(
                color       = Color.White.copy(alpha = 0.40f),
                start       = Offset(x, diagH * 0.82f),
                end         = Offset(x, topSurf - 2f),
                strokeWidth = 1f,
                pathEffect  = dashEffect
            )
            val label = "${diam.roundToInt()}\""
            val lm    = textMeasurer.measure(label, TextStyle(fontSize = 9.sp, color = Color.White))
            val lx    = (x - lm.size.width.toFloat() / 2f).coerceIn(0f, w - lm.size.width.toFloat())
            drawText(lm, topLeft = Offset(lx, 2f))
        }

        // ── Cut lines ───────────────────────────────────────────────
        val beingDragged = draggingCutFt
        for (cut in playerCuts) {
            val isDragging = beingDragged != null && abs(cut - beingDragged) < 0.4
            val x     = if (isDragging) draggingX else (cut / log.lengthFt * w).toFloat()
            val color = if (isDragging) dragColor  else cutColor

            drawLine(color, Offset(x, logTop), Offset(x, logBot), strokeWidth = 5f)
            drawCircle(color = color, radius = 10f, center = Offset(x, logMid))
            drawLine(Color.White, Offset(x - 14f, logMid), Offset(x - 5f,  logMid), strokeWidth = 2.5f)
            drawLine(Color.White, Offset(x +  5f, logMid), Offset(x + 14f, logMid), strokeWidth = 2.5f)

            // Live cut-position label, just above the log body
            val ft      = if (isDragging) (x / w * log.lengthFt) else cut
            val half    = (ft * 2).roundToInt()
            val ftLabel = if (half % 2 == 0) "${half / 2}'" else "${half / 2}.5'"
            val lm      = textMeasurer.measure(ftLabel, TextStyle(fontSize = 9.sp, color = color, fontWeight = FontWeight.Bold))
            val lx      = (x - lm.size.width.toFloat() / 2f).coerceIn(0f, w - lm.size.width.toFloat())
            drawText(lm, topLeft = Offset(lx, diagH - lm.size.height.toFloat() - 2f))
        }

        // ── Foot ruler ───────────────────────────────────────────────
        drawLine(Color.White.copy(alpha = 0.65f), Offset(0f, rulerY), Offset(w, rulerY), strokeWidth = 1.5f)
        val tickPositions = buildList<Double> {
            var ft = 0.0
            while (ft < log.lengthFt - 0.01) { add(ft); ft += 4.0 }
            if (last() < log.lengthFt - 0.01) add(log.lengthFt)
        }
        for (tickFt in tickPositions) {
            val x       = (tickFt / log.lengthFt * w).toFloat().coerceIn(0f, w)
            val isMajor = tickFt % 8.0 < 0.01 || abs(tickFt - log.lengthFt) < 0.01
            val tickLen = if (isMajor) 7f else 4f
            drawLine(
                Color.White.copy(alpha = if (isMajor) 0.80f else 0.50f),
                Offset(x, rulerY - tickLen), Offset(x, rulerY + tickLen),
                strokeWidth = if (isMajor) 1.5f else 1f
            )
            if (isMajor) {
                val label = "${tickFt.toInt()}'"
                val lm    = textMeasurer.measure(label, TextStyle(fontSize = 9.sp, color = Color.White.copy(alpha = 0.85f)))
                val lx    = (x - lm.size.width.toFloat() / 2f).coerceIn(0f, w - lm.size.width.toFloat())
                drawText(lm, topLeft = Offset(lx, rulerY + tickLen + 2f))
            }
        }
    }
}

