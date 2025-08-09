package com.solance.resilio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solance.resilio.R
import com.solance.resilio.model.App
import com.solance.resilio.ui.viewmodel.HomeViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import com.solance.resilio.ui.utils.toBitmapCompat
import com.solance.resilio.ui.utils.extractDominantColor
import com.solance.resilio.ui.utils.isColorDark
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues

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
fun SetTime(
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel()
    val apps by viewModel.allApps.observeAsState(initial = emptyList())
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<App?>(null) }
    val isDarkMode = isSystemInDarkTheme()
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Text(
                            text = "Set Time",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 40.sp
                            )
                        )
                    },
                    actions = {
                        Button(
                            onClick = onNavigateToHome,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Done")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDarkMode) Color(0xFF1F1F1F) else Color(0xFFB0B0B0),
                        titleContentColor = if (isDarkMode) Color.White else Color.Black,
                        navigationIconContentColor = if (isDarkMode) Color.White else Color.Black,
                        actionIconContentColor = if (isDarkMode) Color.White else Color.Black
                    )
                )
            },
            containerColor = if (isDarkMode) Color.Black else Color.White
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(paddingValues)
                    .padding(16.dp)
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (apps.isEmpty()) {
                    Text(
                        text = "No apps to show.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                } else {
                    apps.forEach { app ->
                        BlankScreenAppTimeCard(
                            app = app,
                            viewModel = viewModel,
                            onCardClick = {
                                selectedApp = app
                                showEditDialog = true
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                Spacer(modifier = Modifier.height(30.dp))
            }
        }

        // Floating navigation bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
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
                        isSelected = true,
                        onClick = { /* Already on Set Time */ }
                    )
                    
                    NavigationItem(
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = Color.White
                            )
                        },
                        isSelected = false,
                        onClick = onNavigateToSettings
                    )
                }
            }
        }

        if (showEditDialog && selectedApp != null) {
            BlankScreenEditAppDialog(
                app = selectedApp!!,
                viewModel = viewModel,
                onDismiss = { showEditDialog = false },
                onSave = { updatedApp ->
                    val appWithUpdatedBalance = updatedApp.copy(
                        remainingBalance = updatedApp.dailyLimit
                    )
                    viewModel.updateApp(appWithUpdatedBalance)
                    viewModel.refreshApps()
                    showEditDialog = false
                }
            )
        }
    }
}

@Composable
fun BlankScreenAppTimeCard(
    app: App,
    viewModel: HomeViewModel,
    onCardClick: () -> Unit
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val iconDrawable = remember(app.appId) {
        try {
            packageManager.getApplicationIcon(app.appId)
        } catch (e: Exception) {
            null
        }
    }
    val iconBitmap = remember(iconDrawable) {
        iconDrawable?.toBitmapCompat()
    }
    val dominantColor = remember(iconBitmap) {
        iconBitmap?.extractDominantColor() ?: 0xFFFFFFFF.toInt()
    }
    val remainingTimeMs = viewModel.getRemainingTimeMs(app)
    val colorStatus = viewModel.getRemainingTimeColor(app)
    val textColor = if (isColorDark(dominantColor)) Color.White else Color.Black
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color(dominantColor)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap.asImageBitmap(),
                        contentDescription = app.appName,
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                Text(
                    text = app.appName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            // App info and time
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = dotMatrixFont),
                    fontWeight = FontWeight.SemiBold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Time status indicator
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when (colorStatus) {
                                    "green" -> Color(0xFF4CAF50)
                                    "yellow" -> Color(0xFFFFC107)
                                    "orange" -> Color(0xFFFF9800)
                                    "red" -> Color(0xFFF44336)
                                    else -> Color(0xFF9E9E9E)
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (app.dailyLimit > 0L) {
                            "${viewModel.formatTimeFromMs(remainingTimeMs)} remaining"
                        } else {
                            "No limit set"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }
            // Time limit info
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (app.dailyLimit > 0L) {
                        viewModel.formatTimeFromMs(app.dailyLimit)
                    } else {
                        "∞"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Text(
                    text = "daily limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor
                )
            }
        }
    }
}

@Composable
fun BlankScreenEditAppDialog(
    app: App,
    viewModel: HomeViewModel,
    onDismiss: () -> Unit,
    onSave: (App) -> Unit
) {
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))
    var dailyLimitMinutes by remember { mutableStateOf((app.dailyLimit / 60000).toInt()) }
    var dailyLimitSlider by remember { mutableStateOf(app.dailyLimit / 3600000f) }
    var overrideCount by remember { mutableStateOf(app.overrideCount) }
    var isEnabled by remember { mutableStateOf(app.isEnabled) }
    val quickOptions = listOf(60, 120, 240) // 1h, 2h, 4h in minutes
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isSystemInDarkTheme()) Color(0xFF222222) else Color.White,
        title = {
            Text(
                text = "Edit ${app.appName}",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = dotMatrixFont),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Daily Limit Section
                    Text(
                        text = "Daily Time Limit",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = dotMatrixFont, fontSize = 18.sp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                        value = if (dailyLimitMinutes == 0) "" else dailyLimitMinutes.toString(),
                            onValueChange = { value ->
                            if (value.isBlank()) {
                                dailyLimitMinutes = 0
                            } else {
                                val intValue = value.toIntOrNull() ?: 0
                                dailyLimitMinutes = intValue.coerceIn(0, 480)
                                dailyLimitSlider = (dailyLimitMinutes / 60f).coerceIn(0f, 8f)
                            }
                            },
                            label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp)
                        )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickOptions.forEach { m ->
                            OutlinedButton(
                                onClick = {
                                    dailyLimitMinutes = m
                                    dailyLimitSlider = m / 60f
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp),
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                            ) {
                                Text("${m / 60}h", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                }
                // Slider for daily limit (in hours)
                Column {
                    Slider(
                        value = dailyLimitSlider,
                        onValueChange = {
                            dailyLimitSlider = it
                            dailyLimitMinutes = (it * 60).toInt()
                        },
                        valueRange = 0f..8f,
                        steps = 9,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${dailyLimitSlider.toInt()} hours",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                // Slider for override count
                Text(
                    text = "Override Count",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = dotMatrixFont, fontSize = 18.sp)
                )
                Column {
                    Slider(
                        value = overrideCount.toFloat(),
                        onValueChange = { overrideCount = it.toInt() },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth()
                        )
                    Text(
                        text = "$overrideCount overrides",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                // Enable/Disable Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Enable Time Tracking",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = dotMatrixFont, fontSize = 18.sp),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it }
                    )
                }
                // Current Status
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F0F0))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Current Status",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = dotMatrixFont),
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = "Remaining Time:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Black
                                )
                        Text(
                                    text = viewModel.formatTimeFromMs(app.remainingBalance),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Black
                        )
                            }
                            Column(
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Daily Limit:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Black
                                )
                        Text(
                                    text = viewModel.formatTimeFromMs(app.dailyLimit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Black
                        )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updatedApp = app.copy(
                        dailyLimit = (dailyLimitMinutes * 60000L),
                        overrideCount = overrideCount,
                        isEnabled = isEnabled
                    )
                    onSave(updatedApp)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
} 