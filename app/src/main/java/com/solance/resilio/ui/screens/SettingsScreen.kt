package com.solance.resilio.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solance.resilio.TimedAppRestrictorApplication
import com.solance.resilio.LocalRequestNotificationPermission
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.solance.resilio.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay


@Composable
private fun NavigationItem(
    icon: @Composable () -> Unit,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = CircleShape
                    )
            )
        }
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp)
        ) {
            icon()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToNext: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            val serviceManager = TimedAppRestrictorApplication.getInstance().getServiceManager()
    val requestNotificationPermission = LocalRequestNotificationPermission.current
    val coroutineScope = rememberCoroutineScope()
    val isDarkMode = isSystemInDarkTheme()
    // Add polling efficiency state and setter
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var efficientPolling by remember { mutableStateOf(prefs.getBoolean("efficient_polling", false)) }
    fun setEfficientPolling(value: Boolean) {
        efficientPolling = value
        prefs.edit().putBoolean("efficient_polling", value).apply()
    }
    
    var isTrackingRunning by remember { mutableStateOf(false) }
    var isDailyResetScheduled by remember { mutableStateOf(false) }
    var hasUsageAccess by remember { mutableStateOf(false) }
    var hasOverlayPermission by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember { mutableStateOf(false) }

    fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    // Permission re-check logic for lifecycle events
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Re-check permissions when returning to this screen
                hasUsageAccess = checkUsageAccessPermission(context)
                hasOverlayPermission = checkOverlayPermission(context)
                hasNotificationPermission = checkNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        // Check initial states
        isTrackingRunning = serviceManager.isTrackingServiceRunning()
        // For now, assume daily reset is scheduled if tracking is running
        isDailyResetScheduled = isTrackingRunning
        
        // Check permissions
        hasUsageAccess = checkUsageAccessPermission(context)
        hasOverlayPermission = checkOverlayPermission(context)
        hasNotificationPermission = checkNotificationPermission()
    }
    
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))

    // Dark mode toggle state
    var darkModeEnabled by remember { mutableStateOf(prefs.getBoolean("dark_mode_enabled", false)) }
    fun setDarkModeEnabled(value: Boolean) {
        darkModeEnabled = value
        prefs.edit().putBoolean("dark_mode_enabled", value).apply()
        // TODO: Actually apply dark mode to the app if needed
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 40.sp
                            )
                        )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDarkMode) Color(0xFF1F1F1F) else Color(0xFFB0B0B0),
                        titleContentColor = if (isDarkMode) Color.White else Color.Black
                )
            )
        },
            contentWindowInsets = WindowInsets.systemBars.exclude(WindowInsets.navigationBars),
            containerColor = if (isDarkMode) Color.Black else Color.White
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(1.dp))
            // Permissions Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) MaterialTheme.colorScheme.surface else Color(0xFFF0F0F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Required Permissions",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 18.sp
                            )
                    )
                    
                    Text(
                        text = "The app requires the following permissions to function properly:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Usage Access Permission
                    PermissionStatusItem(
                        title = "Usage Access",
                        description = "Required to monitor app usage and enforce time limits",
                        isGranted = hasUsageAccess,
                        onRequestPermission = {
                            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            context.startActivity(intent)
                        }
                    )
                    
                    // Overlay Permission
                    PermissionStatusItem(
                        title = "Display Over Other Apps",
                        description = "Required to show blocking overlays and timer displays",
                        isGranted = hasOverlayPermission,
                        onRequestPermission = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }
                    )
                    
                    // Notifications Permission
                    PermissionStatusItem(
                        title = "Notifications",
                        description = "Required to alert you when your timer is low or time is up",
                        isGranted = hasNotificationPermission,
                        onRequestPermission = {
                            requestNotificationPermission?.invoke()
                            coroutineScope.launch {
                                delay(1000)
                                hasNotificationPermission = checkNotificationPermission()
                            }
                        }
                    )
                }
            }
            
            // Service Control Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) MaterialTheme.colorScheme.surface else Color(0xFFF0F0F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Usage Tracking Service",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 18.sp
                            )
                    )
                    
                    Text(
                        text = "Controls the background service that monitors app usage and enforces daily limits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                serviceManager.startTrackingService()
                                isTrackingRunning = true
                            },
                            enabled = !isTrackingRunning && hasUsageAccess && hasOverlayPermission,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start Tracking")
                        }
                        
                        Button(
                            onClick = {
                                serviceManager.stopTrackingService()
                                isTrackingRunning = false
                            },
                            enabled = isTrackingRunning,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop Tracking")
                        }
                    }
                    
                    if (isTrackingRunning) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Tracking service is running",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    
                    if (!hasUsageAccess || !hasOverlayPermission) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Required permissions not granted",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
            
            // Daily Reset Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) MaterialTheme.colorScheme.surface else Color(0xFFF0F0F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Daily Reset Schedule",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 18.sp
                            )
                    )
                    
                    Text(
                        text = "Automatically resets daily limits at midnight. This ensures fresh time budgets each day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                serviceManager.scheduleDailyReset()
                                isDailyResetScheduled = true
                            },
                            enabled = !isDailyResetScheduled,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Schedule Reset")
                        }
                        
                        Button(
                            onClick = {
                                serviceManager.cancelDailyReset()
                                isDailyResetScheduled = false
                            },
                            enabled = isDailyResetScheduled,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel Reset")
                        }
                    }
                    

                    
                    if (isDailyResetScheduled) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
            Text(
                                    text = "Daily reset scheduled for midnight",
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Battery Optimization Section
            val packageName = context.packageName
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val isIgnoringBatteryOptimizations = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager.isIgnoringBatteryOptimizations(packageName)
            } else true

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) MaterialTheme.colorScheme.surface else Color(0xFFF0F0F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Battery Optimization",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = dotMatrixFont,
                            fontSize = 18.sp
                        )
                    )
                    
                    Text(
                        text = "Disable battery optimization to ensure reliable timer tracking. This helps prevent the system from restricting the app's background operations.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Battery Optimization",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = if (isIgnoringBatteryOptimizations) "Disabled" else "Enabled",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isIgnoringBatteryOptimizations) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                val intent = Intent().apply {
                                    action = Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isIgnoringBatteryOptimizations)
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(if (isIgnoringBatteryOptimizations) "Change" else "Disable")
                        }
                    }
                }
            }

            // Polling Efficiency Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) MaterialTheme.colorScheme.surface else Color(0xFFF0F0F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Polling Efficiency",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 18.sp
                            )
                    )
                        
                    Text(
                        text = "Enable efficient polling to reduce battery usage. When enabled, app tracking updates every 5 seconds instead of every second.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                        
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Efficient Polling", modifier = Modifier.weight(1f))
                        Switch(
                            checked = efficientPolling,
                            onCheckedChange = { setEfficientPolling(it) }
                        )
                    }
                    }
                }
                Spacer(modifier = Modifier.height(90.dp))
            }
        }
        
        // Floating navigation bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp) // Significantly increased from 40.dp to 80.dp
                .zIndex(1f)
        ) {
            Card(
                modifier = Modifier
                    .width(220.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkMode) Color(0xFF1F1F1F) else Color(0xFFB0B0B0)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavigationItem(
                        icon = {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = "Home",
                                tint = Color.White
                            )
                        },
                        isSelected = false,
                        onClick = onNavigateToHome
                    )
                    
                    NavigationItem(
                        icon = {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Set Time",
                                tint = Color.White
                            )
                        },
                        isSelected = false,
                        onClick = onNavigateToNext // This should navigate to the blank screen
                    )
                    
                    NavigationItem(
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = Color.White
                            )
                        },
                        isSelected = true,
                        onClick = { /* Already on settings */ }
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusItem(
    title: String,
    description: String,
    isGranted: Boolean,
    onRequestPermission: () -> Unit
) {
    val isDarkMode = isSystemInDarkTheme()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkMode) {
                if (isGranted) 
                    MaterialTheme.colorScheme.primaryContainer 
                else 
                    MaterialTheme.colorScheme.surfaceVariant
            } else {
                Color.White
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isGranted) {
                    if (isDarkMode) 
                        MaterialTheme.colorScheme.onPrimaryContainer 
                    else 
                        Color.Black
                } else 
                    MaterialTheme.colorScheme.error
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isGranted) {
                        if (isDarkMode) 
                            MaterialTheme.colorScheme.onPrimaryContainer 
                        else 
                            Color.Black
                    } else 
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isGranted) {
                        if (isDarkMode) 
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) 
                        else 
                            Color.Black.copy(alpha = 0.7f)
                    } else 
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            if (!isGranted) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Grant")
                }
            }
        }
    }
}

private fun checkUsageAccessPermission(context: Context): Boolean {
    return try {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        @Suppress("DEPRECATION")
        val mode = appOps.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        mode == android.app.AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) {
        false
    }
}

private fun checkOverlayPermission(context: Context): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    } catch (e: Exception) {
        false
    }
} 