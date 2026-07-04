package com.example.coach

import android.app.Application
import android.content.pm.ApplicationInfo
import com.pluto.Pluto
import com.pluto.plugins.exceptions.PlutoExceptionsPlugin
import com.pluto.plugins.layoutinspector.PlutoLayoutInspectorPlugin
import com.pluto.plugins.logger.PlutoLoggerPlugin
import com.pluto.plugins.network.PlutoNetworkPlugin
import com.pluto.plugins.preferences.PlutoSharePreferencesPlugin

class CoachApp: Application() {
    override fun onCreate() {
        super.onCreate()
        BuildInfo.isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        Pluto.Installer(this)
            .addPlugin(PlutoLoggerPlugin())
            .addPlugin(PlutoNetworkPlugin())
            .addPlugin(PlutoExceptionsPlugin())
            .addPlugin(PlutoLayoutInspectorPlugin())
            .addPlugin(PlutoLayoutInspectorPlugin())
            .addPlugin(PlutoSharePreferencesPlugin())
            .install()
    }
}