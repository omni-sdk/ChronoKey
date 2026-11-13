package com.chronokey

import android.app.Application

class ChronoKeyApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: ChronoKeyApp
            private set
    }
}