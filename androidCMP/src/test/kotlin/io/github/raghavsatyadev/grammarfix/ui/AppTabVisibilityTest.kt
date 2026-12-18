package io.github.raghavsatyadev.grammarfix.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The hero Fix tab ([AppTab.PLAYGROUND]) is always first and default in every build. Developer
 * tools (samples & RAM telemetry) are gated inside it, while [AppTab.SETUP] is Android-only.
 */
class AppTabVisibilityTest {

  @Test
  fun withAssistantSetup_allTabsArePresentInOrder() {
    val tabs = visibleAppTabs(hasAssistantSetup = true, showDeveloperTools = true)

    assertEquals(AppTab.entries.toList(), tabs)
    assertEquals(AppTab.PLAYGROUND, tabs.first())
  }

  @Test
  fun withoutDeveloperTools_fixHeroTabRemainsFirst() {
    val tabs = visibleAppTabs(hasAssistantSetup = true, showDeveloperTools = false)

    assertTrue(tabs.contains(AppTab.PLAYGROUND))
    assertEquals(
      listOf(AppTab.PLAYGROUND, AppTab.TONES, AppTab.INSIGHTS, AppTab.MODEL, AppTab.SETUP),
      tabs,
    )
  }

  @Test
  fun developerToolsFlag_doesNotDisturbTheSetupFilter() {
    for (showDeveloperTools in listOf(true, false)) {
      assertTrue(
        "Setup belongs to a host that has an AssistantSetup",
        visibleAppTabs(hasAssistantSetup = true, showDeveloperTools).contains(AppTab.SETUP),
      )
      assertFalse(
        "Setup must stay hidden without an AssistantSetup",
        visibleAppTabs(hasAssistantSetup = false, showDeveloperTools).contains(AppTab.SETUP),
      )
    }
  }

  @Test
  fun withoutAssistantSetup_onlySharedTabsRemain() {
    assertEquals(
      listOf(AppTab.PLAYGROUND, AppTab.TONES, AppTab.INSIGHTS, AppTab.MODEL),
      visibleAppTabs(hasAssistantSetup = false, showDeveloperTools = false),
    )
  }

  @Test
  fun defaultTab_isAlwaysVisibleAndIsHeroFix() {
    for (hasAssistantSetup in listOf(true, false)) {
      for (showDeveloperTools in listOf(true, false)) {
        val tabs = visibleAppTabs(hasAssistantSetup, showDeveloperTools)
        val defaultTab = defaultAppTab(showDeveloperTools)
        assertEquals(AppTab.PLAYGROUND, defaultTab)
        assertTrue(
          "default tab must exist for hasAssistantSetup=$hasAssistantSetup " +
            "showDeveloperTools=$showDeveloperTools",
          tabs.contains(defaultTab),
        )
      }
    }
  }
}
