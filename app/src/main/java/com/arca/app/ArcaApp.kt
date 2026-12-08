package com.arca.app

import android.app.Application
import com.arca.app.data.AppContainer

class ArcaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
