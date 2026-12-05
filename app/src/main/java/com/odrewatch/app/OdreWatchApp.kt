package com.odrewatch.app

import android.app.Application
import com.odrewatch.app.ble.BleManager

class OdreWatchApp : Application() {
    lateinit var bleManager: BleManager
        private set

    override fun onCreate() {
        super.onCreate()
        bleManager = BleManager(this)
    }
}
