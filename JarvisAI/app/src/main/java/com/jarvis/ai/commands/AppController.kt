package com.jarvis.ai.commands

import android.content.Context
import android.content.Intent

object AppController {

    fun openApp(context: Context, appName: String): String {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0)

        for (app in apps) {
            val label = pm.getApplicationLabel(app).toString().lowercase()

            if (label.contains(appName.lowercase())) {
                val intent = pm.getLaunchIntentForPackage(app.packageName)

                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    return "Opening $label"
                }
            }
        }

        return "App not found"
    }
}
