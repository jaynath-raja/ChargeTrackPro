package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.DarkSlateBorder
import com.example.viewmodel.ChargerViewModel

@Composable
fun SettingsScreen(viewModel: ChargerViewModel) {
    val context = LocalContext.current
    val userSettings by viewModel.settings.collectAsState()
    
    val isDark = isSystemInDarkTheme()
    val borderColor = if (isDark) DarkSlateBorder else SlateBorder
    val primaryColor = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("settings_screen_root"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Settings Heading
        item {
            Column {
                Text(
                    text = "Preferences",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = primaryColor
                )
                Text(
                    text = "Configure background tracking alert options",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Section 1: Alert Toggles (Notifications, Sound, Vibrations)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_alerts_card")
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
                    SettingSectionTitle(title = "Alerts & Notifications", icon = Icons.Default.NotificationsActive)
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingToggleItem(
                        title = "Enable Tracking Notifications",
                        subtext = "Present alert banners on charging connect / disconnect.",
                        checked = userSettings.notificationsEnabled,
                        onCheckedChange = {
                            viewModel.updateSettings(userSettings.copy(notificationsEnabled = it))
                        },
                        tag = "toggle_notif"
                    )

                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 12.dp))

                    SettingToggleItem(
                        title = "Vibration Feedback",
                        subtext = "Gently vibrate device on power source changes.",
                        checked = userSettings.vibrationEnabled,
                        onCheckedChange = {
                            viewModel.updateSettings(userSettings.copy(vibrationEnabled = it))
                        },
                        enabled = userSettings.notificationsEnabled,
                        tag = "toggle_vibration"
                    )

                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 12.dp))

                    SettingToggleItem(
                        title = "Play Sound Alert",
                        subtext = "Play native system notification chime.",
                        checked = userSettings.soundEnabled,
                        onCheckedChange = {
                            viewModel.updateSettings(userSettings.copy(soundEnabled = it))
                        },
                        enabled = userSettings.notificationsEnabled,
                        tag = "toggle_sound"
                    )
                }
            }
        }

        // Section 2: Automated Actions (Auto-deletion)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_cleanup_card")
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
                    SettingSectionTitle(title = "Automated Cleanups", icon = Icons.Default.CleaningServices)

                    Spacer(modifier = Modifier.height(12.dp))

                    SettingToggleItem(
                        title = "Auto Delete Old Logs",
                        subtext = "Automatically strip logs past specified days index to optimize storage.",
                        checked = userSettings.autoDeleteOld,
                        onCheckedChange = {
                            viewModel.updateSettings(userSettings.copy(autoDeleteOld = it))
                        },
                        tag = "toggle_autodelete"
                    )

                    if (userSettings.autoDeleteOld) {
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        Text(
                            text = "Auto-Deletion Threshold (Days):",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(7, 30, 90).forEach { days ->
                                val isSelected = userSettings.autoDeleteDays == days
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) primaryColor
                                            else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)
                                        )
                                        .clickable {
                                            viewModel.updateSettings(userSettings.copy(autoDeleteDays = days))
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("autodelete_days_$days"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$days Days",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Visual Themes (System, Light, Dark)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_theme_card")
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
                    SettingSectionTitle(title = "App Theme Mode", icon = Icons.Default.Palette)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("System", "Light", "Dark").forEach { themeMode ->
                            val isSelected = userSettings.themeMode == themeMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) primaryColor
                                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)
                                    )
                                    .clickable {
                                        viewModel.updateSettings(userSettings.copy(themeMode = themeMode))
                                        Toast.makeText(context, "$themeMode theme selected.", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 12.dp)
                                    .testTag("theme_btn_$themeMode"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = themeMode,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Backup & Restores (Simulation of Local-only safety)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_backup_card")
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
                    SettingSectionTitle(title = "Backup & Restore", icon = Icons.Default.Backup)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Your logs are fully localized to this device and private. You can trigger simulated local diagnostic snapshot backups below.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                Toast.makeText(context, "Local DB backup created successfully in system sandbox cache.", Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_local_backup")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                Toast.makeText(context, "Local DB restore simulated. Re-indexed current entities.", Toast.LENGTH_LONG).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_local_restore")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section 5: Brand statement
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "ChargeTrack Pro v1.0.0",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Text(
                        text = "Local Storage Secured • Red/White Custom Engine",
                        fontSize = 10.sp,
                        color = Color.LightGray
                    )
                    Text(
                        text = "Made By Jaynath Raja",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingSectionTitle(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun SettingToggleItem(
    title: String,
    subtext: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.onBackground else Color.Gray
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtext,
                fontSize = 11.sp,
                color = Color.Gray,
                lineHeight = 14.sp
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))

        val primaryColor = MaterialTheme.colorScheme.primary
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = primaryColor,
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
            ),
            modifier = Modifier.testTag("${tag}_switch")
        )
    }
}
