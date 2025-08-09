package com.solance.resilio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.solance.resilio.ui.components.WelcomeDialog
import com.solance.resilio.ui.navigation.AppNavigation
import com.solance.resilio.ui.theme.TimedAppRestrictorTheme
import com.solance.resilio.utils.SharedPreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalRequestNotificationPermission = staticCompositionLocalOf<(() -> Unit)?>{ null }

class MainActivity : ComponentActivity() {
    
    private lateinit var sharedPreferencesManager: SharedPreferencesManager
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle permission result if needed
    }
    
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize shared preferences manager
        sharedPreferencesManager = SharedPreferencesManager(this)
        
        // Show the splash screen
        val splashScreen = installSplashScreen()

        // Hold the splash for a minimum duration (e.g., 1200ms)
        var keepSplash = true
        splashScreen.setKeepOnScreenCondition { keepSplash }

        // Launch a coroutine to delay splash removal
        CoroutineScope(Dispatchers.Main).launch {
            delay(1200) // 1200ms = 1.2 seconds
            keepSplash = false
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            CompositionLocalProvider(
                LocalRequestNotificationPermission provides { requestNotificationPermission() }
            ) {
                TimedAppRestrictorTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val navController = rememberNavController()
                        
                        // Check if this is the first launch
                        var showWelcomeDialog by remember { mutableStateOf(sharedPreferencesManager.isFirstLaunch()) }
                        
                        // Main app content
                        AppNavigation(navController = navController)
                        
                        // Show welcome dialog if it's the first launch
                        if (showWelcomeDialog) {
                            WelcomeDialog(
                                onDismiss = {
                                    sharedPreferencesManager.setFirstLaunchComplete()
                                    showWelcomeDialog = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}