package com.example.wvbucking.ui.bucking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wvbucking.model.BuckingResult
import com.example.wvbucking.model.LogSegment
import com.example.wvbucking.viewmodel.BuckingViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuckingResultScreen(
    viewModel: BuckingViewModel,
    onBack: () -> Unit
) {
    val result by viewModel.buckingResult.collectAsState()
    val stemVolume by viewModel.stemVolume.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Optimization Result") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (result == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                VisualCuttingMap(
                    result = result!!,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(16.dp)
                )

                ResultsDashboard(
                    result = result!!,
                    stemVolume = stemVolume,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun VisualCuttingMap(
    result: BuckingResult,
    modifier: Modifier = Modifier
) {
    val segments = result.segments
    if (segments.isEmpty()) return

    val totalLength = segments.last().endPosition
    
    val woodBrown = Color(0xFF8D6E63)
    val cutColor = MaterialTheme.colorScheme.error

    Column(modifier = modifier) {
        Text("Stem Cutting Map", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val verticalCenter = canvasHeight / 2
            
            segments.forEach { segment ->
                val startX = (segment.startPosition / totalLength).toFloat() * canvasWidth
                val endX = (segment.endPosition / totalLength).toFloat() * canvasWidth
                
                val maxDisplayDiam = canvasHeight * 0.6f
                val scale = if (segments.isNotEmpty()) maxDisplayDiam / segments.first().buttDiameter.toFloat() else 1f
                
                val startYHalf = (segment.buttDiameter * scale) / 2
                val endYHalf = (segment.topDiameter * scale) / 2
                
                val path = Path().apply {
                    moveTo(startX, verticalCenter - startYHalf.toFloat())
                    lineTo(endX, verticalCenter - endYHalf.toFloat())
                    lineTo(endX, verticalCenter + endYHalf.toFloat())
                    lineTo(startX, verticalCenter + startYHalf.toFloat())
                    close()
                }
                
                drawPath(path, color = woodBrown)
                drawPath(path, color = Color.Black, style = Stroke(width = 1f))
                
                if (startX > 0) {
                    drawLine(
                        color = cutColor,
                        start = Offset(startX, 0f),
                        end = Offset(startX, canvasHeight),
                        strokeWidth = 4f
                    )
                }
            }
            
            val lastX = canvasWidth
            drawLine(
                color = cutColor,
                start = Offset(lastX, 0f),
                end = Offset(lastX, canvasHeight),
                strokeWidth = 4f
            )
        }
        
        Row(modifier = Modifier.fillMaxWidth()) {
            segments.forEach { segment ->
                val weight = (segment.endPosition - segment.startPosition).toFloat()
                Box(modifier = Modifier.weight(if (weight > 0f) weight else 0.001f), contentAlignment = Alignment.Center) {
                    Text(
                        segment.product.name, 
                        fontSize = 10.sp, 
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ResultsDashboard(
    result: BuckingResult,
    stemVolume: Double,
    modifier: Modifier = Modifier
) {
    val volumeRecovery = if (stemVolume > 0) (result.totalVolume / stemVolume) * 100 else 0.0

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Projected Value", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "$" + String.format(Locale.US, "%.2f", result.totalValue),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        InfoBit(label = "Volume Recovery", value = String.format(Locale.US, "%.1f", volumeRecovery) + "%")
                        InfoBit(label = "Total Volume", value = String.format(Locale.US, "%.2f", result.totalVolume) + " m³")
                    }
                }
            }
        }

        item {
            Text("Segment Breakdown", style = MaterialTheme.typography.titleMedium)
        }

        items(result.segments) { segment ->
            SegmentRow(segment)
        }
    }
}

@Composable
fun InfoBit(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SegmentRow(segment: LogSegment) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(segment.product.name, fontWeight = FontWeight.Bold)
                Text(
                    String.format(Locale.US, "%.2f", segment.startPosition) + "m to " + String.format(Locale.US, "%.2f", segment.endPosition) + "m (" + String.format(Locale.US, "%.2f", segment.product.length) + "m)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$" + String.format(Locale.US, "%.2f", segment.value), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
                Text("Ø " + String.format(Locale.US, "%.1f", segment.buttDiameter) + "cm → " + String.format(Locale.US, "%.1f", segment.topDiameter) + "cm", fontSize = 10.sp)
            }
        }
    }
}
