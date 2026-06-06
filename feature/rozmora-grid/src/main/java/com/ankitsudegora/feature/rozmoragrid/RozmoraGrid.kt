package com.ankitsudegora.feature.rozmoragrid

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class GridDay(
    val dateMillis: Long,
    val activityCount: Int, // Total tasks, habits completed/resisted
    val focusSeconds: Long,
    val formattedDate: String
)

@Composable
fun RozmoraGrid(
    days: List<GridDay>,
    modifier: Modifier = Modifier,
    onDaySelected: (GridDay?) -> Unit = {}
) {
    val completedColor = Color(0xFF2E7D32) // Emerald Green
    val emptyColor = Color(0xFFE0E0E0) // Gray
    val selectedBorderColor = MaterialTheme.colorScheme.primary

    var selectedIndex by remember(days) { mutableStateOf<Int?>(null) }
    var selectedDay by remember(days) { mutableStateOf<GridDay?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Rozmora Grid (Activity History)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "Daily tracker of completed tasks, habits, and focus hours.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val density = LocalDensity.current
            val cellSpacing = 4.dp
            val cols = 14
            val rows = 7
            val spacingPx = with(density) { cellSpacing.toPx() }

            val cellWidth = (with(density) { maxWidth.toPx() } - (spacingPx * (cols - 1))) / cols
            val cellHeight = (with(density) { maxHeight.toPx() } - (spacingPx * (rows - 1))) / rows
            val size = Size(cellWidth, cellHeight)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(days) {
                        detectTapGestures { offset ->
                            val col = (offset.x / (cellWidth + spacingPx)).toInt().coerceIn(0, cols - 1)
                            val row = (offset.y / (cellHeight + spacingPx)).toInt().coerceIn(0, rows - 1)
                            val index = col * rows + row
                            if (index < days.size) {
                                selectedIndex = index
                                val day = days[index]
                                selectedDay = day
                                onDaySelected(day)
                            } else {
                                selectedIndex = null
                                selectedDay = null
                                onDaySelected(null)
                            }
                        }
                    }
            ) {
                for (col in 0 until cols) {
                    for (row in 0 until rows) {
                        val index = col * rows + row
                        if (index < days.size) {
                            val day = days[index]
                            val x = col * (cellWidth + spacingPx)
                            val y = row * (cellHeight + spacingPx)

                            // Compute color intensity based on activity
                            val activityVal = day.activityCount + (day.focusSeconds / 300f).toInt()
                            val color = when {
                                activityVal == 0 -> emptyColor
                                activityVal == 1 -> completedColor.copy(alpha = 0.25f)
                                activityVal == 2 -> completedColor.copy(alpha = 0.5f)
                                activityVal == 3 -> completedColor.copy(alpha = 0.75f)
                                else -> completedColor
                            }

                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, y),
                                size = size,
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )

                            // Draw selection indicator
                            if (selectedIndex == index) {
                                drawRoundRect(
                                    color = selectedBorderColor,
                                    topLeft = Offset(x - 1.dp.toPx(), y - 1.dp.toPx()),
                                    size = Size(size.width + 2.dp.toPx(), size.height + 2.dp.toPx()),
                                    cornerRadius = CornerRadius(2.dp.toPx()),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        // Show details of the selected day
        selectedDay?.let { day ->
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = day.formattedDate,
                    fontSize = 12.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Completed Actions: ${day.activityCount}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Focus Time: ${day.focusSeconds / 60}m ${day.focusSeconds % 60}s",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
