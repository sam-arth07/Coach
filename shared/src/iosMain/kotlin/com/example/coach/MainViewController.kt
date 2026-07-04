package com.example.coach

import androidx.compose.ui.window.ComposeUIViewController
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
fun MainViewController() = ComposeUIViewController {
    BuildInfo.isDebug = kotlin.native.Platform.isDebugBinary
    App()
}
