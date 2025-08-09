package com.solance.resilio.ui.screens

// Removed unused Intent import
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solance.resilio.R
import com.solance.resilio.model.App
import com.solance.resilio.ui.utils.extractDominantColor
import com.solance.resilio.ui.utils.isColorDark
import com.solance.resilio.ui.utils.toBitmapCompat
import com.solance.resilio.ui.viewmodel.HomeViewModel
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
fun HomeScreen(
    onNavigateToAppPicker: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToNext: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val apps by viewModel.allApps.observeAsState(emptyList())
    val context = LocalContext.current
    val isDarkMode = isSystemInDarkTheme()
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))
    
    // State for edit dialog
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<App?>(null) }
    
    // Apps loaded effect
    LaunchedEffect(apps) {
        // Apps have been loaded
    }
    
    // Refresh apps when screen becomes visible
    LaunchedEffect(Unit) {
        viewModel.refreshApps()
    }
    
    // Refresh apps when returning to the screen
    DisposableEffect(Unit) {
        onDispose {
        }
    }
    
    // Add periodic refresh to ensure UI stays updated
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000) // Refresh every 5 seconds
            viewModel.refreshApps()
        }
    }
    
    // Handle card click to show edit dialog
    fun onCardClick(app: App) {
        selectedApp = app
        showEditDialog = true
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                    title = {
                        Box(
                            modifier = Modifier
                                .border(
                                    width = 2.dp,
                                    color = if (isDarkMode) Color.White else Color.Black,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Resilio",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = dotMatrixFont,
                                    fontSize = 40.sp
                                )
                            )
                        }
                    },
                colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDarkMode) Color(0xFF1F1F1F) else Color(0xFFB0B0B0),
                        titleContentColor = if (isDarkMode) Color.White else Color.Black
                ),
                actions = {
                    // No debugging buttons for production
                }
            )
        },
            contentWindowInsets = WindowInsets.systemBars.exclude(WindowInsets.navigationBars),
            containerColor = if (isDarkMode) Color.Black else Color.White
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .background(if (isDarkMode) Color.Black else Color.White),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                item { Spacer(modifier = Modifier.height(2.dp)) }
            if (apps.isEmpty()) {
                item {
                    EmptyStateCard(onAddApps = onNavigateToAppPicker)
                }
            } else {
                items(apps) { app ->
                    AppTimeCard(
                        app = app,
                        viewModel = viewModel,
                        onCardClick = { onCardClick(app) }
                    )
                }
            }
                
                // Add button below the last card
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        FloatingActionButton(
                            onClick = onNavigateToAppPicker,
                            containerColor = if (isDarkMode) Color(0xFF2A2A2A) else Color(0xFFB0B0B0), // Match app navigation color
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier.size(40.dp) // Reduced from 48.dp to 40.dp
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add App",
                                modifier = Modifier.size(20.dp), // Reduced from 24.dp to 20.dp
                                tint = Color.White // White icon for better contrast
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(150.dp)) }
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
                        isSelected = true,
                        onClick = { /* Already on home */ }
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
                        isSelected = false,
                        onClick = onNavigateToSettings
                    )
                }
            }
        }
        
        // Show app card dialog when an app is selected
        if (showEditDialog && selectedApp != null) {
            EditAppDialog(
                app = selectedApp!!,
                viewModel = viewModel,
                onDismiss = { showEditDialog = false },
                onSave = { } // Not used in this simplified dialog
            )
        }
    }
}

@Composable
fun EmptyStateCard(onAddApps: () -> Unit) {
    val isDarkMode = isSystemInDarkTheme()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAddApps() },
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkMode) Color(0xFF222222) else Color(0xFFB0B0B0)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No Apps Added",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap to add your first app and set time limits",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = Color.White
            )
        }
    }
}

@Composable
fun AppTimeCard(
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
    val textColor = if (isColorDark(dominantColor)) Color.White else Color.Black
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(horizontal = 4.dp)
            .clickable { onCardClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color(dominantColor)
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap.asImageBitmap(),
                    contentDescription = app.appName,
                    modifier = Modifier.size(72.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    text = app.appName.take(1).uppercase(),
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun EditAppDialog(
    app: App,
    viewModel: HomeViewModel,
    onDismiss: () -> Unit,
    onSave: (App) -> Unit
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
    
        androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Semi-transparent overlay that handles clicks
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.1f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
            )
                        Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(dominantColor)
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    // App icon in top right corner (slightly smaller)
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap.asImageBitmap(),
                            contentDescription = app.appName,
                            modifier = Modifier
                                .size(70.dp)
                                .align(Alignment.TopEnd),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .background(
                                    Color.White.copy(alpha = 0.2f),
                                    CircleShape
                                )
                                .align(Alignment.TopEnd),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.appName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    // App name and info on the left
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(end = 100.dp, top = 40.dp) // Make space for icon and move down
                    ) {
                        // App name (big text with dot matrix font)
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily(Font(R.font.dot_matrix))
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Remaining time (bigger text, no green color)
                        Text(
                            text = "Remaining: ${viewModel.formatTimeFromMs(app.remainingBalance)}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily(Font(R.font.dot_matrix))
                            ),
                            color = when (viewModel.getRemainingTimeColor(app)) {
                                "red" -> Color.Red
                                "orange" -> Color(0xFFFF8C00)
                                "yellow" -> Color.Yellow
                                "green" -> Color.White
                                else -> Color.Gray
                            },
                            fontWeight = FontWeight.Medium
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // Override count (bigger text)
                        Text(
                            text = "Overrides: ${app.overrideCount}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily(Font(R.font.dot_matrix))
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    // Daily limit in bottom right corner with border
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .border(
                                width = 2.dp,
                                color = Color.White,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = viewModel.formatTimeFromMs(app.dailyLimit),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily(Font(R.font.dot_matrix))
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            
                            Text(
                                text = "LIMIT",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily(Font(R.font.dot_matrix))
                                ),
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    
                    // Enabled status in bottom left corner (no border)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 4.dp, bottom = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(
                                        if (app.isEnabled) Color.Green else Color.Red,
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (app.isEnabled) "Enabled" else "Disabled",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily(Font(R.font.dot_matrix))
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
} 

@Composable
fun InfoRow(
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
} 