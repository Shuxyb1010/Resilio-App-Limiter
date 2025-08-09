package com.solance.resilio.service

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.solance.resilio.R
import com.solance.resilio.data.AppDatabase
import com.solance.resilio.model.App
import com.solance.resilio.repo.AppRepository
import com.solance.resilio.ui.utils.extractDominantColor
import com.solance.resilio.ui.utils.toBitmapCompat
import kotlinx.coroutines.launch

class BlockingOverlayActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "BlockingOverlayActivity"
        private const val OVERRIDE_TIME_MS = 5 * 60 * 1000L // 5 minutes
    }
    
    private lateinit var repository: AppRepository
    private var appId: String = ""
    private var appName: String = ""
    private var overrideCount: Int = 0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Set up overlay window using basic fullscreen approach
        @Suppress("DEPRECATION")
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        
        // Use modern APIs for screen and lock behavior
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Set system navigation bar color using modern approach
        val isDarkMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            window.navigationBarColor = if (isDarkMode) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !isDarkMode
        
        // Get intent data
        appId = intent.getStringExtra("app_id") ?: ""
        appName = intent.getStringExtra("app_name") ?: ""
        overrideCount = intent.getIntExtra("override_count", 0)
        
        Log.d(TAG, "Received intent data - appId: $appId, appName: $appName, overrideCount: $overrideCount")
        
        repository = AppRepository(AppDatabase.getDatabase(this).appDao())
        
        // Verify the app data from database
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val app = repository.getAppByAppId(appId)
                if (app != null) {
                    Log.d(TAG, "Database app data - overrideCount: ${app.overrideCount}, remainingBalance: ${app.remainingBalance}")
                    // Update the override count from database if it's different
                    if (app.overrideCount != overrideCount) {
                        Log.d(TAG, "Override count mismatch! Intent: $overrideCount, Database: ${app.overrideCount}")
                        overrideCount = app.overrideCount
                    }
                } else {
                    Log.w(TAG, "App not found in database: $appId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting app from database", e)
            }
        }
        
        setContent {
            var currentApp by remember { mutableStateOf<App?>(null) }
            var currentOverrideCount by remember { mutableStateOf(overrideCount) }
            
            // Refresh app and override count from database
            LaunchedEffect(Unit) {
                try {
                    val app = repository.getAppByAppId(appId)
                    if (app != null) {
                        Log.d(TAG, "UI refresh - Database override count: ${app.overrideCount}")
                        currentOverrideCount = app.overrideCount
                        currentApp = app
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error refreshing override count in UI", e)
                }
            }
            
            BlockingOverlayScreen(
                app = currentApp,
                overrideCount = currentOverrideCount,
                onBackToHome = { finish() },
                onOverride = { handleOverride() },
                onContinueUnlimited = { handleContinueUnlimited() }
            )
        }
        
        Log.d(TAG, "Blocking overlay shown for $appName (ID: $appId)")
    }
    
    private fun handleOverride() {
        if (overrideCount > 0) {
            // Use a proper coroutine scope for database operations
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                try {
                    val app = repository.getAppByAppId(appId)
                    if (app != null) {
                        // Decrement override count and add override time
                        val updatedApp = app.copy(
                            overrideCount = app.overrideCount - 1,
                            remainingBalance = OVERRIDE_TIME_MS
                        )
                        repository.updateApp(updatedApp)
                        
                        // Start timer overlay for override time
                        val intent = Intent(this@BlockingOverlayActivity, TimerOverlayService::class.java).apply {
                            action = "START_TIMER"
                            putExtra("app_id", appId)
                            putExtra("app_name", appName)
                            putExtra("remaining_balance", OVERRIDE_TIME_MS)
                            putExtra("is_override", true)
                        }
                        startService(intent)
                        
                        // Launch the target app
                        val launchIntent = packageManager.getLaunchIntentForPackage(appId)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(launchIntent)
                        }
                        
                        // Finish activity on main thread
                        runOnUiThread {
                            finish()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("BlockingOverlayActivity", "Error handling override", e)
                }
            }
        }
    }
    
    private fun handleContinueUnlimited() {
        // Disable tracking for this app and launch it
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val app = repository.getAppByAppId(appId)
                if (app != null) {
                    val updatedApp = app.copy(
                        isEnabled = false // Disable tracking
                    )
                    repository.updateApp(updatedApp)
                    // Launch the target app
                    val launchIntent = packageManager.getLaunchIntentForPackage(appId)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(launchIntent)
                    }
                    runOnUiThread { finish() }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling unlimited continue", e)
            }
        }
    }
    
    // Prevent back button from dismissing overlay - user must choose an option
    // No need to override onBackPressed as the activity won't finish when back is pressed
}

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

@Composable
fun BlockingOverlayScreen(
    app: App?,
    overrideCount: Int,
    onBackToHome: () -> Unit,
    onOverride: () -> Unit,
    onContinueUnlimited: () -> Unit
) {
    val isDarkMode = isSystemInDarkTheme()
    val context = LocalContext.current
    val dotMatrixFont = FontFamily(Font(R.font.dot_matrix))
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDarkMode) Color.Black else Color.White),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(150.dp))
            if (app != null) {
                // "Blocked" text
                Text(
                    text = "BLOCKED",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = dotMatrixFont,
                        fontSize = 48.sp
                    ),
                    color = if (isDarkMode) Color.White else Color.Black
                )
                Spacer(modifier = Modifier.height(16.dp))
                // Card UI (same as AppTimeCard)
                val packageManager = context.packageManager
                val iconDrawable = remember(app.appId) {
                    try { packageManager.getApplicationIcon(app.appId) } catch (e: Exception) { null }
                }
                val iconBitmap = remember(iconDrawable) { iconDrawable?.toBitmapCompat() }
                val dominantColor = remember(iconBitmap) { iconBitmap?.extractDominantColor() ?: 0xFFFFFFFF.toInt() }
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .height(195.dp)
                        .padding(horizontal = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF222222)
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
                                modifier = Modifier.size(56.dp),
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
                Spacer(modifier = Modifier.height(32.dp))
            }
            // Only show the two buttons
            Column(
                modifier = Modifier.fillMaxWidth(0.92f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Circular Home Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .size(96.dp)
                            .background(
                                color = if (isDarkMode) Color(0xFF888888) else Color(0xFF444444),
                                shape = CircleShape
                            )
                    ) {
                                                                            Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Home",
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = dotMatrixFont, fontSize = 22.sp),
                        color = if (isDarkMode) Color.White else Color.Black
                    )
                }
                if (overrideCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Override (+5 min) - $overrideCount left",
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = dotMatrixFont),
                            color = if (isDarkMode) Color.White else Color.Black
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        IconButton(
                            onClick = onOverride,
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = if (isDarkMode) Color(0xFF888888) else Color(0xFF444444),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Override",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Continue (Unlimited)",
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = dotMatrixFont),
                            color = if (isDarkMode) Color.White else Color.Black
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        IconButton(
                            onClick = onContinueUnlimited,
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = if (isDarkMode) Color(0xFF888888) else Color(0xFF444444),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Continue Unlimited",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        // Remove the bottom app navigation bar (Box with Card/Row/NavigationItem) from the UI
        // (Delete the Box with Card/Row/NavigationItem for the app nav bar at the bottom)
    }
} 
