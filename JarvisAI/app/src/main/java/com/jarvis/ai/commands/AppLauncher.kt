package com.jarvis.ai.commands

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

class AppLauncher(private val context: Context) {

    fun openApp(appName: String): String {
        val packageManager = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val pkgAppsList = packageManager.queryIntentActivities(mainIntent, 0)
        
        val targetApp = pkgAppsList.find { 
            it.loadLabel(packageManager).toString().lowercase().contains(appName.lowercase())
        }

        return if (targetApp != null) {
            val label = targetApp.loadLabel(packageManager).toString()
            val packageName = targetApp.activityInfo.packageName
            val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            if (intent != null) {
                context.startActivity(intent)
                "Opening $label"
            } else {
                "App not found"
            }
        } else {
            "App not found"
        }
    }
}
