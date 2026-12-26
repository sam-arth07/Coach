package com.example.coach

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.coach.core.link.AppLinks
import kmp.push.PushAndroid

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A recreated activity still has the intent it was started with.
        if (savedInstanceState == null) openLink(intent)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        PushAndroid.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        // Reopening the app from the recents list repeats the intent as well.
        val isRepeated = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (intent.action == Intent.ACTION_VIEW && !isRepeated) intent.dataString?.let(AppLinks::open)
    }
}
