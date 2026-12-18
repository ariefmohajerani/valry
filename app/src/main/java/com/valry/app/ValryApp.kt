package com.valry.app

import android.app.Application
import com.valry.app.core.firebase.ValryAppCheckInitializer
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ValryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ValryAppCheckInitializer.init(this)
    }
}
