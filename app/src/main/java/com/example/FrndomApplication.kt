package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class FrndomApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val apiKey = BuildConfig.FIREBASE_API_KEY
                val appId = BuildConfig.FIREBASE_APP_ID
                val projectId = BuildConfig.FIREBASE_PROJECT_ID
                val databaseUrl = BuildConfig.FIREBASE_DATABASE_URL

                if (apiKey.isNotBlank() && appId.isNotBlank() && projectId.isNotBlank()) {
                    val options = FirebaseOptions.Builder()
                        .setApiKey(apiKey)
                        .setApplicationId(appId)
                        .setProjectId(projectId)
                        .setDatabaseUrl(if (databaseUrl.isNotBlank()) databaseUrl else "https://$projectId.firebaseio.com")
                        .build()
                    FirebaseApp.initializeApp(this, options)
                    Log.d("FrndomApplication", "Firebase successfully initialized manually from Secrets.")
                } else {
                    FirebaseApp.initializeApp(this)
                    Log.d("FrndomApplication", "Firebase successfully initialized from google-services.json.")
                }
            }
        } catch (e: Throwable) {
            Log.w("FrndomApplication", "Firebase initialization error: ${e.message}", e)
        }
    }
}
