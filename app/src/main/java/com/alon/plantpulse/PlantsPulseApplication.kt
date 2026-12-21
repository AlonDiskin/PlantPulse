package com.alon.plantpulse

import android.app.Application
import com.alon.plantpulse.settings.ui.theme.AppTheme
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PlantsPulseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AppTheme.applySaved(this)
    }
}