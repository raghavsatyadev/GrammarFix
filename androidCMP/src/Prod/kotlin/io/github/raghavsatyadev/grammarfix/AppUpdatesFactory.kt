package io.github.raghavsatyadev.grammarfix

import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.NoOpAppUpdates

/** The Play build never updates itself: Google Play does, and it may not install packages. */
@Suppress("UNUSED_PARAMETER")
fun createAppUpdates(context: Context): AppUpdates = NoOpAppUpdates(BuildConfig.VERSION_NAME)
