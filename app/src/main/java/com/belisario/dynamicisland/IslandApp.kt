package com.belisario.dynamicisland

import android.app.Application
import com.belisario.dynamicisland.data.SettingsStore

class IslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsStore.init(this)
    }
}
