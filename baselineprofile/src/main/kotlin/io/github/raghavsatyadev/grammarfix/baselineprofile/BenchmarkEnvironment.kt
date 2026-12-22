package io.github.raghavsatyadev.grammarfix.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

private const val DEFAULT_TARGET_APP_ID = "io.github.raghavsatyadev.grammarfix"

/** The tested app's id, injected by the `targetAppId` instrumentation argument. */
internal fun targetPackageName(): String =
  InstrumentationRegistry.getArguments().getString("targetAppId")?.takeIf { it.isNotBlank() }
    ?: DEFAULT_TARGET_APP_ID

private const val FIND_TIMEOUT_MS = 2_000L
private const val SETTLE_MS = 700L

private fun pattern(alternatives: String): Pattern =
  Pattern.compile(".*($alternatives).*", Pattern.CASE_INSENSITIVE)

internal fun MacrobenchmarkScope.settle(delayMs: Long = SETTLE_MS) {
  device.waitForIdle(3_000L)
  Thread.sleep(delayMs)
}

private fun MacrobenchmarkScope.find(label: String, timeoutMs: Long = FIND_TIMEOUT_MS): UiObject2? {
  val p = pattern(label)
  return device.wait(Until.findObject(By.desc(p)), timeoutMs)
    ?: device.wait(Until.findObject(By.text(p)), timeoutMs)
}

internal fun MacrobenchmarkScope.clickOptional(label: String): Boolean {
  val target = find(label) ?: return false
  target.click()
  settle()
  return true
}

/**
 * Leaves the first-run guide and turns down the logs prompt that opens shortly after it; both cover
 * the app on a fresh install. Fails when the home screen still isn't there, so a blocked run never
 * ships a profile without the main screens.
 */
internal fun MacrobenchmarkScope.dismissFirstRun() {
  clickOptional("Skip")
  clickOptional("Not now")
  check(find("Insights") != null) { "The home screen never appeared" }
}

/** Opens a bottom-bar tab (a description on the phone bar, a label on the wide rail). */
internal fun MacrobenchmarkScope.openTab(title: String) = clickOptional(title)

internal fun MacrobenchmarkScope.scrollDownAndUp() {
  val x = device.displayWidth / 2
  val low = (device.displayHeight * 0.75).toInt()
  val high = (device.displayHeight * 0.25).toInt()
  device.swipe(x, low, x, high, 40)
  settle()
  device.swipe(x, high, x, low, 40)
  settle()
}
