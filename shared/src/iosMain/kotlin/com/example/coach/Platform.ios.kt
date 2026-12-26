package com.example.coach

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

class IOSPlatform : Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

@Composable
actual fun SystemAppearance(isDark: Boolean) {
    SideEffect {
        UIApplication.sharedApplication.setStatusBarStyle(
            if (isDark) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent
        )
    }
}

/**
 * Returns a lambda that presents a [UIActivityViewController] from the key
 * window's root view controller. Keep minimal — matching the existing style
 * in this file. Integrator note: if UIApplication.keyWindow returns null on
 * iOS 15+ devices, switch to iterating connectedScenes.
 */
@Composable
actual fun rememberShareText(): (String) -> Unit = remember {
    { text: String ->
        val activityVC = UIActivityViewController(
            activityItems = listOf(text),
            applicationActivities = null
        )
        UIApplication.sharedApplication.keyWindow?.rootViewController
            ?.presentViewController(activityVC, animated = true, completion = null)
    }
}

/** Points, which are 2 or 3 pixels each. */
actual val readablePhotoSize: Int = 800
