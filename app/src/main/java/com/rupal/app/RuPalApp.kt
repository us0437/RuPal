package com.rupal.app

import android.app.Application
import android.content.Context
import com.rupal.app.capture.CaptureRecorder
import com.rupal.app.data.KeyManager
import com.rupal.app.data.RuPalDatabase

class RuPalApp : Application() {

    val database: RuPalDatabase by lazy {
        RuPalDatabase.open(this, KeyManager(this).databasePassphrase())
    }

    val recorder: CaptureRecorder by lazy { CaptureRecorder(database.captureDao()) }

    override fun onCreate() {
        super.onCreate()
        System.loadLibrary("sqlcipher")
    }
}

val Context.rupal: RuPalApp get() = applicationContext as RuPalApp
