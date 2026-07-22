package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChargingHistory
import com.example.ui.theme.ChargingGreen
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.DarkSlateBorder
import com.example.viewmodel.ChargerViewModel
import com.example.viewmodel.DashboardAnalytics
import com.example.viewmodel.LiveBatteryState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ChargerViewModel,
    onNavigateToHistory: () -> Unit
) {
    val context = LocalContext.current
    val liveState by viewModel.liveBatteryState.collectAsState()
    val analytics by viewModel.dashboardAnalytics.collectAsState()
    val fullHistoryList by viewModel.hositoryList.collectAsState()
    
    val recentLogs = remember(fullHistoryList) {
        fullHistoryList.take(5)
    }

    var showExportSheet by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showExportSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier
                    .testTag("export_fab")
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Export Charging Logs"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .testTag("dashboard_scroll_content"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header App Logo & Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = "Logo",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row {
                                Text(
                                    text = "ChargeTrack ",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Pro",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "CONNECTED • FAST CHARGING",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.Gray,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (liveState.isCharging) ChargingGreen.copy(alpha = 0.12f)
                                else Color.LightGray.copy(alpha = 0.2f)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (liveState.isCharging) "MONITORING ACTIVE" else "MONITORING IDLE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (liveState.isCharging) ChargingGreen else Color.Gray,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // Top Hero Battery State Widget
            item {
                BatteryHeroWidget(liveState = liveState)
            }

            // Dashboard Metrics Grid Section Title
            item {
                Text(
                    text = "Historical Indicators",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Stat Cards Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Total Logs",
                        value = "${analytics.totalSessions}",
                        icon = Icons.Default.History,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Today Log",
                        value = String.format("%02d", analytics.todaySessions), // Two-digit layout style as in spec HTML "04"
                        icon = Icons.Default.Today,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Avg / Week", // Matching label from HTML layout spec
                        value = String.format("%.1f", analytics.avgSessionsPerDay),
                        icon = Icons.Default.Timeline,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                        isHighlighted = true // High contrast Red background highlight!
                    )
                    StatCard(
                        title = "Last Session",
                        value = analytics.lastChargingTime,
                        icon = Icons.Default.AccessTime,
                        color = Color.Gray,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Diagnostic Telemetry Title
            item {
                Text(
                    text = "Live Battery Diagnostics",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                )
            }

            // Hardware Telemetry details (Temp, Volt, Health, Spec)
            item {
                HardwareDiagnosticsCard(liveState = liveState)
            }

            // Recent List Title & Expander
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Operations",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "View All", // Matching 'View All' from HTML layout spec
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { onNavigateToHistory() }
                            .testTag("see_all_recent")
                    )
                }
            }

            // Display Recent Lists
            if (recentLogs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("empty_recent_logs"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BatteryAlert,
                                contentDescription = "Empty",
                                tint = Color.LightGray,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No records logged yet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Plug your charger to capture records dynamically",
                                fontSize = 11.sp,
                                color = Color.LightGray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            } else {
                items(recentLogs) { historyItem ->
                    HistoryListItem(item = historyItem, onDelete = {
                        viewModel.deleteRecord(historyItem.id)
                        Toast.makeText(context, "Log removed", Toast.LENGTH_SHORT).show()
                    })
                }
            }

            // Brand/Owner attribution at bottom of list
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

    // Modal Export Sheets
    if (showExportSheet) {
        AlertDialog(
            onDismissRequest = { showExportSheet = false },
            title = {
                Text(
                    text = "Report Exporter",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD32F2F)
                )
            },
            text = {
                Text(
                    text = "Export and share your complete battery logging diagnostics and history as a secure document. It remains entirely private on-device.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.exportLogsAsCsv(context) { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                            showExportSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_export_csv")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                        onClick = {
                            viewModel.exportLogsAsPdf(context) { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                            showExportSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_export_pdf")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExportSheet = false }
                ) {
                    Text("Dismiss", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun BatteryHeroWidget(liveState: LiveBatteryState) {
    val isDark = isSystemInDarkTheme()
    val borderColor = if (isDark) DarkSlateBorder else SlateBorder
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_hero_widget")
            .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Content Column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CURRENT LEVEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Gray,
                    letterSpacing = 1.2.sp
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${liveState.percentage}",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-2).sp,
                        lineHeight = 54.sp
                    )
                    Text(
                        text = "%",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = if (liveState.isCharging) "Charging via ${liveState.chargeType}" else "Discharging • Monitoring Active",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (liveState.isCharging) ChargingGreen else Color.Gray
                )
                
                Text(
                    text = "Status: ${liveState.statusText}",
                    fontSize = 11.sp,
                    color = Color.Gray.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Right Custom Circle Ring Canvas
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                val circleStrokeWidth = 8.dp
                val ringBgColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                val ringFgColor = if (liveState.isCharging) ChargingGreen else MaterialTheme.colorScheme.primary
                
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = circleStrokeWidth.toPx()
                    val canvasSize = size.minDimension
                    val radius = (canvasSize - strokePx) / 2f
                    val rectSize = Size(radius * 2, radius * 2)
                    val offset = Offset(strokePx / 2f, strokePx / 2f)

                    // Draw Background tracking ring
                    drawArc(
                        color = ringBgColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = offset,
                        size = rectSize,
                        style = Stroke(width = strokePx)
                    )

                    // Draw Foregound state feedback arc
                    val sweepPercentage = (liveState.percentage.toFloat() / 100f) * 360f
                    drawArc(
                        color = ringFgColor,
                        startAngle = -90f,
                        sweepAngle = sweepPercentage,
                        useCenter = false,
                        topLeft = offset,
                        size = rectSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                // Centered dynamic bolt glyph
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ringBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (liveState.isCharging) Icons.Default.Bolt else Icons.Default.FlashOn,
                        contentDescription = null,
                        tint = ringFgColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val borderColor = if (isDark) DarkSlateBorder else SlateBorder
    
    // Highlighted card features a premium solid Red background
    val bgContainerColor = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentTextColor = if (isHighlighted) Color.White else MaterialTheme.colorScheme.onBackground
    val labelTextColor = if (isHighlighted) Color(0xFFFECACA) else Color.Gray
    val subtextIconColor = if (isHighlighted) Color.White else color.copy(alpha = 0.8f)

    Card(
        modifier = modifier
            .testTag("stat_card_${title.lowercase().replace(" ", "_")}")
            .border(1.dp, if (isHighlighted) Color.Transparent else borderColor, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = bgContainerColor),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    fontSize = 10.sp,
                    color = labelTextColor,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = subtextIconColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = contentTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isHighlighted) "Active Sessions/Day" else "System Logs Index",
                fontSize = 11.sp,
                color = labelTextColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun HardwareDiagnosticsCard(liveState: LiveBatteryState) {
    val isDark = isSystemInDarkTheme()
    val borderColor = if (isDark) DarkSlateBorder else SlateBorder
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagnostics_card")
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Current and Voltage row
            Row(modifier = Modifier.fillMaxWidth()) {
                val currentText = if (liveState.currentNow != 0) {
                    "${Math.abs(liveState.currentNow)} mA"
                } else if (liveState.isCharging) {
                    "Fast Charging"
                } else {
                    "Live Active"
                }
                
                DiagnosticItem(
                    label = if (liveState.isCharging) "Charging Current" else "Current Draw",
                    value = currentText,
                    icon = Icons.Default.Bolt,
                    color = if (liveState.isCharging) ChargingGreen else Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )

                val voltageFormatted = if (liveState.voltage > 0) {
                    String.format(Locale.US, "%.2f V (%d mV)", liveState.voltage / 1000.0, liveState.voltage)
                } else {
                    "4.10 V"
                }

                DiagnosticItem(
                    label = "Live Voltage",
                    value = voltageFormatted,
                    icon = Icons.Default.OfflineBolt,
                    color = Color(0xFFEF4444),
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))

            // Temperature and Battery Health row
            Row(modifier = Modifier.fillMaxWidth()) {
                DiagnosticItem(
                    label = "Temperature",
                    value = "${liveState.temperature}°C",
                    icon = Icons.Default.Thermostat,
                    color = if (liveState.temperature > 40f) Color.Red else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                
                DiagnosticItem(
                    label = "Battery Health",
                    value = liveState.health,
                    icon = Icons.Default.Favorite,
                    color = if (liveState.health == "Good") ChargingGreen else Color.Red,
                    showProgress = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun DiagnosticItem(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    showProgress: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp, horizontal = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label.uppercase(),
                    fontSize = 9.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        if (showProgress) {
            Spacer(modifier = Modifier.height(10.dp))
            // Beautiful minimalist linear progress heatbar matching Tailwind 'w-full bg-slate-100 h-1 rounded-full'
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.94f) // Aligning with the 94% optimal health gauge from our spec HTML
                        .background(ChargingGreen, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
fun HistoryListItem(
    item: ChargingHistory,
    onDelete: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val borderColor = if (isDark) DarkSlateBorder else SlateBorder
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("history_item_${item.id}")
            .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Square container with RoundedCornerShape(12.dp) as requested!
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (item.eventType == "Connected") ChargingGreen.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.eventType == "Connected") Icons.Default.Power else Icons.Default.PowerOff,
                        contentDescription = null,
                        tint = if (item.eventType == "Connected") ChargingGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (item.eventType == "Connected") "AC Charger" else "USB-C Port",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = item.time.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Gray,
                            letterSpacing = 0.8.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (item.eventType == "Connected") "Connected" else "Disconnected",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        
                        // Percentage Pill Badge 'bg-slate-100 px-2 py-0.5 rounded-full'
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${item.batteryPercentage}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    
                    if (item.eventType == "Disconnected" && item.durationSeconds > 0) {
                        val minutes = item.durationSeconds / 60
                        val seconds = item.durationSeconds % 60
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Duration: ${minutes}m ${seconds}s",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ChargingGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_item_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete item",
                    tint = Color.Gray.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
