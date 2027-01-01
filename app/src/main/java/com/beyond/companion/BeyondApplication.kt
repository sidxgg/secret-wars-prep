package com.beyond.companion

import android.app.Application
import com.beyond.companion.di.AppContainer

class BeyondApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
