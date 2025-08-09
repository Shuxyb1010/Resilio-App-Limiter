package com.solance.resilio.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.solance.resilio.R
import com.solance.resilio.data.AppDatabase
import com.solance.resilio.repo.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class TimerOverlayService : Service() {
    
    companion object {
        private const val TAG = "TimerOverlayService"
        private const val NOTIFICATION_ID = 1002
        private const val CHANNEL_ID = "timer_overlay_channel"
        private const val LOW_TIMER_NOTIFICATION_ID = 1003 // New ID for low timer
    }
    
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var isTimerRunning = false
    private var remainingTimeMs: Long = 0L
    private var appId: String = ""
    private var appName: String = ""
    private var isOverride: Boolean = false
    private var serviceJob: Job? = null
    private var serviceScope: CoroutineScope? = null
    private var lowTimerNotificationSent = false // Track if low timer notification sent
    
    // Database repository for updating app balance
    private lateinit var repository: AppRepository
    
    // UI elements
    private var appNameTextView: TextView? = null
    private var timerTextView: TextView? = null
    private var overrideTextView: TextView? = null
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Timer overlay service created")
        repository = AppRepository(AppDatabase.getDatabase(this).appDao())
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Timer overlay service started")
        
        when (intent?.action) {
            "START_TIMER" -> {
                // Stop any existing timer first
                if (isTimerRunning) {
                    Log.d(TAG, "Stopping existing timer for $appName before starting new one")
                    stopTimerOverlay()
                }
                
                appId = intent.getStringExtra("app_id") ?: ""
                appName = intent.getStringExtra("app_name") ?: ""
                remainingTimeMs = intent.getLongExtra("remaining_balance", 0L)
                isOverride = intent.getBooleanExtra("is_override", false)
                startTimerOverlay()
            }
            "REFRESH_TIMER" -> {
                // Update timer with new data without stopping
                val newAppId = intent.getStringExtra("app_id") ?: ""
                val newAppName = intent.getStringExtra("app_name") ?: ""
                val newRemainingTimeMs = intent.getLongExtra("remaining_balance", 0L)
                val newIsOverride = intent.getBooleanExtra("is_override", false)
                
                Log.d(TAG, "Refreshing timer for $newAppName with new balance: ${newRemainingTimeMs}ms")
                
                // Update the current values
                appId = newAppId
                appName = newAppName
                remainingTimeMs = newRemainingTimeMs
                isOverride = newIsOverride
                
                // Update the display immediately
                updateTimerDisplay(remainingTimeMs)
                
                // Update the notification
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(NOTIFICATION_ID, createNotification())
                
                Log.d(TAG, "Timer refreshed successfully for $appName")
            }
            "STOP_TIMER" -> stopTimerOverlay()
            "SHOW_OVERLAY" -> {
                // Show overlay again if timer is running but overlay is hidden
                if (isTimerRunning && overlayView == null) {
                    Log.d(TAG, "Showing overlay again for $appName")
                    showOverlayAgain()
                }
            }
        }
        
        return START_NOT_STICKY // Use NOT_STICKY for better lifecycle management
    }
    
    private fun startTimerOverlay() {
        if (isTimerRunning) return
        
        try {
            isTimerRunning = true
            lowTimerNotificationSent = false // Reset flag for new timer
            // Re-initialize job and scope for each timer
            serviceJob = SupervisorJob()
            serviceScope = CoroutineScope(Dispatchers.Main + serviceJob!!)
            startForeground(NOTIFICATION_ID, createNotification())
            
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            
            val params = WindowManager.LayoutParams().apply {
                // Use TYPE_APPLICATION_OVERLAY for Android 8+ or fallback to TYPE_PHONE
                type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }
                format = PixelFormat.TRANSLUCENT
                flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                width = WindowManager.LayoutParams.WRAP_CONTENT
                height = WindowManager.LayoutParams.WRAP_CONTENT
                gravity = Gravity.TOP or Gravity.START
                x = 100
                y = 200
            }
            
            // Create a simple Android View-based overlay
            overlayView = createOverlayView()
            
            windowManager?.addView(overlayView, params)
            Log.d(TAG, "Timer overlay added successfully for $appName with ${remainingTimeMs}ms")
            
            // Start countdown timer
            serviceScope?.launch {
                var timeLeft = remainingTimeMs
                Log.d(TAG, "Starting countdown timer for $appName with ${timeLeft}ms")
                
                while (isTimerRunning && timeLeft > 0) {
                    delay(1000) // Update every second
                    timeLeft -= 1000
                    
                    Log.d(TAG, "Timer tick: ${timeLeft}ms remaining for $appName")
                    
                    updateTimerDisplay(timeLeft)
                    
                    // Send low timer notification if needed
                    if (!lowTimerNotificationSent && timeLeft < 60000) {
                        sendLowTimerNotification(timeLeft)
                        lowTimerNotificationSent = true
                    }
                    
                    // Update database with new remaining time
                    updateDatabaseBalance(timeLeft)
                    
                    if (timeLeft <= 0) {
                        // Time's up - show blocking overlay
                        Log.d(TAG, "Time's up for $appName, showing blocking overlay")
                        updateDatabaseBalance(0L) // Set to 0 in database
                        stopTimerOverlayAndService()
                        showBlockingOverlay()
                        break
                    }
                }
                
                Log.d(TAG, "Timer countdown loop ended for $appName")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting timer overlay", e)
            // Fallback: just show notification
            showNotificationOnly()
        }
    }
    
    private fun createOverlayView(): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // Set a pill-shaped background
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 96f
                setColor(0x88000000.toInt()) // mostly opaque white, modern look
            }
            setPadding(32, 32, 32, 32)
        }
        // Choose text color based on background (semi-transparent black, so use white)
        val textColor = 0xFFFFFFFF.toInt()
        // App name
        // (Removed app name text)
        // Timer and close button in a horizontal row
        val timerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        timerTextView = TextView(this).apply {
            textSize = 25f
            setTextColor(textColor)
            gravity = Gravity.CENTER
            // Set dot matrix font from res/font using ResourcesCompat
            val dotMatrixTypeface = ResourcesCompat.getFont(context, com.solance.resilio.R.font.dot_matrix)
            if (dotMatrixTypeface != null) {
                setTypeface(dotMatrixTypeface, Typeface.BOLD)
            } else {
                setTypeface(null, Typeface.BOLD)
            }
            // Set fixed width to 80dp for tighter fit
            layoutParams = LinearLayout.LayoutParams(dpToPx(80), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        timerRow.addView(timerTextView)
        val closeButton = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setOnClickListener { hideTimerOverlay() }
            // Make the button circular with a semi-transparent red background
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0x88FF4444.toInt())
            }
            // Remove all padding for a perfect circle
            setPadding(0, 0, 0, 0)
            scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            layoutParams = LinearLayout.LayoutParams(96, 96)
        }
        timerRow.addView(closeButton)
        layout.addView(timerRow)
        // Override indicator
        if (isOverride) {
            overrideTextView = TextView(this).apply {
                text = "OVERRIDE"
                textSize = 10f
                setTextColor(textColor)
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
            }
            layout.addView(overrideTextView)
        }
        // Set initial timer display
        updateTimerDisplay(remainingTimeMs)
        // Make overlay movable by dragging
        layout.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            override fun onTouch(v: View?, event: android.view.MotionEvent): Boolean {
                val params = overlayView?.layoutParams as? WindowManager.LayoutParams ?: return false
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    android.view.MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager?.updateViewLayout(overlayView, params)
                        return true
                    }
                }
                return false
            }
        })
        return layout
    }
    
    private fun updateTimerDisplay(timeMs: Long) {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(timeMs)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(timeMs) % 60
        val timeText = String.format("%02d:%02d", minutes, seconds)
        
        // Ensure we're on the main thread and the view exists
        if (timerTextView != null) {
            timerTextView?.post {
                try {
                    timerTextView?.text = timeText
                    // Change color to bright red when less than 1 minute remaining, otherwise white
                    if (timeMs < 60000) {
                        timerTextView?.setTextColor(0xFFFF4444.toInt()) // bright red
                    } else {
                        timerTextView?.setTextColor(0xFFFFFFFF.toInt()) // white
                    }
                    Log.d(TAG, "Updated timer display: $timeText for $appName")
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating timer display", e)
                }
            }
        } else {
            Log.w(TAG, "Timer text view is null, cannot update display")
        }
    }
    
    private fun updateDatabaseBalance(newBalance: Long) {
        serviceScope?.launch {
            try {
                val app = repository.getAppByAppId(appId)
                if (app != null) {
                    val updatedApp = app.copy(remainingBalance = newBalance)
                    repository.updateApp(updatedApp)
                    Log.d(TAG, "Updated database balance for $appName to ${newBalance}ms")
                } else {
                    Log.w(TAG, "App not found in database: $appId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating database balance for $appName", e)
            }
        }
    }
    
    private fun stopTimerOverlay() {
        Log.d(TAG, "Stopping timer overlay for $appName")
        isTimerRunning = false
        serviceJob?.cancel()
        
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
                overlayView = null
                Log.d(TAG, "Timer overlay view removed successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error removing overlay view", e)
            }
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        // Don't call stopSelf() here - let the service keep running for app switches
    }
    
    private fun hideTimerOverlay() {
        Log.d(TAG, "Hiding timer overlay for $appName (timer continues running)")
        
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
                overlayView = null
                Log.d(TAG, "Timer overlay view hidden successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error hiding overlay view", e)
            }
        }
        
        // Keep the timer running and service active
        // Don't stop the timer or cancel the job
    }
    
    private fun showOverlayAgain() {
        if (overlayView != null) {
            Log.d(TAG, "Overlay already visible for $appName")
            return
        }
        
        try {
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            
            val params = WindowManager.LayoutParams().apply {
                // Use TYPE_APPLICATION_OVERLAY for Android 8+ or fallback to TYPE_PHONE
                type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }
                format = PixelFormat.TRANSLUCENT
                flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                width = WindowManager.LayoutParams.WRAP_CONTENT
                height = WindowManager.LayoutParams.WRAP_CONTENT
                gravity = Gravity.TOP or Gravity.START
                x = 100
                y = 200
            }
            
            // Create a new overlay view
            overlayView = createOverlayView()
            
            windowManager?.addView(overlayView, params)
            Log.d(TAG, "Timer overlay shown again for $appName")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing overlay again for $appName", e)
        }
    }
    
    private fun stopTimerOverlayAndService() {
        Log.d(TAG, "Stopping timer overlay and service for $appName")
        isTimerRunning = false
        serviceJob?.cancel()
        
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
                overlayView = null
                Log.d(TAG, "Timer overlay view removed successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error removing overlay view", e)
            }
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf() // Only call stopSelf() when manually closing
    }
    
    private fun showBlockingOverlay() {
        val intent = Intent(this, BlockingOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("app_id", appId)
            putExtra("app_name", appName)
        }
        startActivity(intent)
    }
    
    private fun showNotificationOnly() {
        // If overlay fails, show a persistent notification instead
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Time Remaining: $appName")
            .setContentText("${TimeUnit.MILLISECONDS.toMinutes(remainingTimeMs)} minutes left")
            .setSmallIcon(R.mipmap.ic_r_dotmatrix_foreground)
            .setOngoing(true)
            .build()
        
        startForeground(NOTIFICATION_ID, notification)
    }
    
    private fun sendLowTimerNotification(timeLeft: Long) {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(timeLeft)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(timeLeft) % 60
        val timeText = String.format("%02d:%02d", minutes, seconds)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Time Running Out for $appName!")
            .setContentText("Less than 1 minute left: $timeText")
            .setSmallIcon(R.mipmap.ic_r_dotmatrix_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(false)
            .build()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(LOW_TIMER_NOTIFICATION_ID, notification)
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Timer Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows countdown timer overlay"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        // Create intent to show overlay again when notification is tapped
        val showOverlayIntent = Intent(this, TimerOverlayService::class.java).apply {
            action = "SHOW_OVERLAY"
            putExtra("app_id", appId)
            putExtra("app_name", appName)
            putExtra("remaining_balance", remainingTimeMs)
            putExtra("is_override", isOverride)
        }
        
        val pendingIntent = PendingIntent.getService(
            this, 0, showOverlayIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Timer Active")
            .setContentText("Tracking time for $appName (tap to show overlay)")
            .setSmallIcon(R.mipmap.ic_r_dotmatrix_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        super.onDestroy()
        stopTimerOverlay()
        // Clean up any other resources if needed
        Log.d(TAG, "Timer overlay service destroyed")
    }

    // Utility to convert dp to pixels
    fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()
} 
