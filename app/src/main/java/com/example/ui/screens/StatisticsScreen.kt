package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChargingHistory
import com.example.ui.theme.ChargingGreen
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.DarkSlateBorder
import com.example.viewmodel.ChargerViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StatisticsScreen(viewModel: ChargerViewModel) {
    val fullHistoryList by viewModel.hositoryList.collectAsState()
    val isDark = isSystemInDarkTheme()
    val borderColor = if (isDark) DarkSlateBorder else SlateBorder
    val primaryColor = MaterialTheme.colorScheme.primary

    // Calculate chart values
    val dailyCounts = remember(fullHistoryList) {
        calculatePast7DaysCounts(fullHistoryList)
    }

    val ratioData = remember(fullHistoryList) {
        calculateConnectDisconnectRatio(fullHistoryList)
    }

    val hourlyPeriodCounts = remember(fullHistoryList) {
        calculateHourlyPatterns(fullHistoryList)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("statistics_screen_root"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stats main title
        item {
            Column {
                Text(
                    text = "Charging Analytics",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = primaryColor
                )
                Text(
                    text = "Calculates local operational activity patterns",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (fullHistoryList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp)
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QueryStats,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Insufficient Data",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Charts will populate automatically once charging operations are registered on this device.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Chart 1: Daily Charging Count (Bar Chart)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_count_chart_card")
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = primaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Weekly Activity Count",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        WeeklyBarChart(dailyCounts = dailyCounts)

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Represents total connect actions occurred in the last 7 days.",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            // Chart 2: Ratio Chart (Donut Chart)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ratio_chart_card")
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = primaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Connect vs Disconnect Ratio",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        RatioDonutChart(ratio = ratioData)
                    }
                }
            }

            // Chart 3: Hourly Charging Densities
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_heatmap_card")
                        .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = primaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Charging Pattern Analytics",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        PatternAnalyticsGrid(hourlyPeriodCounts = hourlyPeriodCounts)
                    }
                }
            }

            // Brand/Owner attribution at bottom of statistics list
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Made By Jaynath Raja",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

// Custom High-Fidelity Bar Chart Composable
@Composable
fun WeeklyBarChart(dailyCounts: List<DayCount>) {
    val maxCount = dailyCounts.maxOfOrNull { it.count } ?: 1
    val normalizedMax = if (maxCount == 0) 1 else maxCount
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            dailyCounts.forEach { item ->
                val barProgress = item.count.toFloat() / normalizedMax

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${item.count}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.count > 0) primaryColor else Color.Gray,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    // Draw the physical bar
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height((barProgress * 100).coerceAtLeast(6f).dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        primaryColor,
                                        tertiaryColor
                                    )
                                ),
                                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                            )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = item.dayLabel,
                        fontSize = 11.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// Custom Donut Ring Ratio Chart
@Composable
fun RatioDonutChart(ratio: HistoryRatio) {
    val total = ratio.connected + ratio.disconnected
    val connectPercent = if (total > 0) (ratio.connected.toFloat() / total * 100) else 50f
    val disconnectPercent = if (total > 0) (ratio.disconnected.toFloat() / total * 100) else 50f
    
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        Canvas(
            modifier = Modifier
                .size(110.dp)
                .testTag("donut_canvas")
        ) {
            val strokeWidth = 14.dp.toPx()
            val canvasSize = size.minDimension
            val radius = (canvasSize - strokeWidth) / 2f
            val rectSize = Size(radius * 2, radius * 2)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            // Draw Connected Sweep Arc
            val sweepAngleConnected = (connectPercent / 100f) * 360f
            drawArc(
                color = primaryColor,
                startAngle = -90f,
                sweepAngle = sweepAngleConnected,
                useCenter = false,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Draw Disconnected Sweep Arc
            val sweepAngleDisconnected = (disconnectPercent / 100f) * 360f
            drawArc(
                color = tertiaryColor,
                startAngle = -90f + sweepAngleConnected,
                sweepAngle = sweepAngleDisconnected,
                useCenter = false,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(start = 16.dp)
        ) {
            LegendItem(label = "Connections", count = ratio.connected, percent = connectPercent, color = primaryColor)
            Spacer(modifier = Modifier.height(10.dp))
            LegendItem(label = "Disconnections", count = ratio.disconnected, percent = disconnectPercent, color = tertiaryColor)
        }
    }
}

@Composable
fun LegendItem(label: String, count: Int, percent: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = "$label: $count",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = String.format("%.1f%% of overall activities", percent),
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

// Pattern Analytics Heatmap Rows
@Composable
fun PatternAnalyticsGrid(hourlyPeriodCounts: Map<String, Int>) {
    val totalPeriodSessions = hourlyPeriodCounts.values.sum()
    val normalizedTotal = if (totalPeriodSessions == 0) 1 else totalPeriodSessions

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        hourlyPeriodCounts.forEach { (period, count) ->
            val ratioVal = count.toFloat() / normalizedTotal
            val percentString = String.format("%.1f%%", ratioVal * 100)

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = period,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$count logs ($percentString)",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Custom Linear gauge progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(4.dp)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = ratioVal.coerceAtLeast(0.01f))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)
                                ),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }
    }
}

// Helper Calculation Models & Groupings
data class DayCount(val dayLabel: String, val count: Int)
data class HistoryRatio(val connected: Int, val disconnected: Int)

fun calculatePast7DaysCounts(historyList: List<ChargingHistory>): List<DayCount> {
    val result = mutableListOf<DayCount>()
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val dayLabelFormatter = SimpleDateFormat("EEE", Locale.getDefault())

    val now = Calendar.getInstance()
    now.add(Calendar.DAY_OF_YEAR, -6) // Backtrack 7 days

    for (i in 0 until 7) {
        val targetDateStr = formatter.format(now.time)
        val dayAbbrev = dayLabelFormatter.format(now.time)

        val countForDay = historyList.count {
            it.eventType == "Connected" && it.date == targetDateStr
        }

        result.add(DayCount(dayAbbrev, countForDay))
        now.add(Calendar.DAY_OF_YEAR, 1)
    }

    return result
}

fun calculateConnectDisconnectRatio(historyList: List<ChargingHistory>): HistoryRatio {
    val connect = historyList.count { it.eventType == "Connected" }
    val disconnect = historyList.count { it.eventType == "Disconnected" }
    return HistoryRatio(connect, disconnect)
}

fun calculateHourlyPatterns(historyList: List<ChargingHistory>): Map<String, Int> {
    val periods = mapOf(
        "Morning (6:00 - 12:00)" to 0,
        "Afternoon (12:00 - 18:00)" to 0,
        "Evening (18:00 - 22:00)" to 0,
        "Night (22:00 - 6:00)" to 0
    ).toMutableMap()

    for (item in historyList) {
        if (item.eventType != "Connected") continue
        
        try {
            val parts = item.time.split(":")
            if (parts.isNotEmpty()) {
                val hour = parts[0].toInt()
                when (hour) {
                    in 6..11 -> periods["Morning (6:00 - 12:00)"] = (periods["Morning (6:00 - 12:00)"] ?: 0) + 1
                    in 12..17 -> periods["Afternoon (12:00 - 18:00)"] = (periods["Afternoon (12:00 - 18:00)"] ?: 0) + 1
                    in 18..21 -> periods["Evening (18:00 - 22:00)"] = (periods["Evening (18:00 - 22:00)"] ?: 0) + 1
                    else -> periods["Night (22:00 - 6:00)"] = (periods["Night (22:00 - 6:00)"] ?: 0) + 1
                }
            }
        } catch (e: Exception) {
            // Safe parser ignore
        }
    }

    return periods
}
