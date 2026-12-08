package com.mutenroid.meteosix

import android.app.Application
import com.mutenroid.meteosix.di.AppContainer
import com.mutenroid.meteosix.work.RefreshScheduler

class MeteoSixApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        RefreshScheduler.schedule(this, 30)
    }
}
