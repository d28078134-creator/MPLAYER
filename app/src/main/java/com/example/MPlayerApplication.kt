package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class MPlayerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
            Log.d("MPlayerApplication", "FirebaseApp initialized successfully")
        } catch (e: Exception) {
            Log.e("MPlayerApplication", "FirebaseApp initialization skipped or failed: ${e.message}")
        }
    }
}
