package com.solance.resilio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.livedata.observeAsState
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solance.resilio.ui.viewmodel.AppPickerViewModel
import com.solance.resilio.ui.viewmodel.InstalledApp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemBars
import com.solance.resilio.R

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
fun AppPickerScreen(
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToNext: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: AppPickerViewModel = viewModel()
) {
    val installedApps by viewModel.installedApps.observeAsState(emptyList())
    val selectedCount = viewModel.getSelectedAppsCount()
    val configuredCount = viewModel.getConfiguredAppsCount()
    val isDarkMode = isSystemInDarkTheme()
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))
    
    // App state effect
    LaunchedEffect(selectedCount, configuredCount, installedApps) {
        // App states have been updated
    }
    
    // Apps change effect
    LaunchedEffect(installedApps) {
        // Installed apps have changed
    }
    
    // Function to handle navigation back with auto-save
    fun handleNavigateBack() {
        if (configuredCount > 0) {
            viewModel.saveSelectedApps()
        }
        onNavigateBack()
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                    title = {
                        Text(
                            text = "Select Apps",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = dotMatrixFont,
                                fontSize = 40.sp
                            )
                        )
                },
                actions = {
                    if (configuredCount > 0) {
                            Button(
                            onClick = {
                                viewModel.saveSelectedApps()
                            onNavigateToNext()
                        },
                        colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Next")
                            }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDarkMode) Color(0xFF1F1F1F) else Color(0xFFB0B0B0),
                        titleContentColor = if (isDarkMode) Color.White else Color.Black,
                        actionIconContentColor = if (isDarkMode) Color.White else Color.Black
                    )
                )
            },
            contentWindowInsets = WindowInsets.systemBars.exclude(WindowInsets.navigationBars),
            containerColor = if (isDarkMode) Color.Black else Color.White
    ) { paddingValues ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 100.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                    .background(if (isDarkMode) Color.Black else Color.White),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (installedApps.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(1.dp))
                    EmptyStateCard()
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(1.dp))
                }
                items(installedApps) { app ->
                    AppCard(
                        app = app,
                        onCardClick = { 
                            viewModel.toggleAppSelection(app.appId) 
                        }
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(96.dp))
                }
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
                        isSelected = false,
                        onClick = onNavigateToNext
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
    }
}

@Composable
fun EmptyStateCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "No Apps Found",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No user-installed apps were found. This might be due to permissions or device restrictions.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun AppCard(
    app: InstalledApp,
    onCardClick: () -> Unit
) {
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))
    val isDarkMode = isSystemInDarkTheme()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clickable { onCardClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkMode) {
                if (app.isSelected) Color(0xFF666666) else Color(0xFF222222)
            } else {
                if (app.isSelected) Color(0xFFCCCCCC) else Color(0xFFF0F0F0)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Icon
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (app.icon != null) {
                    // Convert Drawable to ImageBitmap
                    val bitmap = app.icon.toBitmap()
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = app.appName,
                        modifier = Modifier.size(48.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = app.appName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = dotMatrixFont
                        ),
                        color = if (isDarkMode) Color.White else Color.Black
                    )
                }
                
                // Selection indicator
                if (app.isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00FF00)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.Black,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // App Name
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = dotMatrixFont,
                    fontSize = 14.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (isDarkMode) Color.White else Color.Black
            )
            

        }
    }
}