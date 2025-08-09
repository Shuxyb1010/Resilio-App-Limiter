package com.solance.resilio.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "BootReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                Log.d(TAG, "Boot completed, starting tracking service")
                startTrackingService(context)
            }
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Log.d(TAG, "App updated, starting tracking service")
                startTrackingService(context)
            }
        }
    }
    
    private fun startTrackingService(context: Context) {
        val serviceIntent = Intent(context, UsageTrackingService::class.java).apply {
            action = "START_TRACKING"
        }
        try {
            context.startForegroundService(serviceIntent)
            Log.d(TAG, "Tracking service started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start tracking service", e)
        }
    }
} 
