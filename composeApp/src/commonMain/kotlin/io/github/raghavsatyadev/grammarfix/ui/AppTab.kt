package io.github.raghavsatyadev.grammarfix.ui

import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_edit_note
import grammarfix.composeapp.generated.resources.ic_edit_note_filled
import grammarfix.composeapp.generated.resources.ic_insights
import grammarfix.composeapp.generated.resources.ic_insights_filled
import grammarfix.composeapp.generated.resources.ic_memory
import grammarfix.composeapp.generated.resources.ic_memory_filled
import grammarfix.composeapp.generated.resources.ic_palette
import grammarfix.composeapp.generated.resources.ic_palette_filled
import grammarfix.composeapp.generated.resources.ic_tune
import grammarfix.composeapp.generated.resources.ic_tune_filled
import grammarfix.composeapp.generated.resources.tab_insights
import grammarfix.composeapp.generated.resources.tab_model
import grammarfix.composeapp.generated.resources.tab_playground
import grammarfix.composeapp.generated.resources.tab_setup
import grammarfix.composeapp.generated.resources.tab_tones
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

enum class AppTab(
  val title: StringResource,
  val selectedIcon: DrawableResource,
  val icon: DrawableResource,
) {
  PLAYGROUND(
    Res.string.tab_playground,
    Res.drawable.ic_edit_note_filled,
    Res.drawable.ic_edit_note,
  ),
  TONES(Res.string.tab_tones, Res.drawable.ic_palette_filled, Res.drawable.ic_palette),
  INSIGHTS(Res.string.tab_insights, Res.drawable.ic_insights_filled, Res.drawable.ic_insights),
  MODEL(Res.string.tab_model, Res.drawable.ic_memory_filled, Res.drawable.ic_memory),
  SETUP(Res.string.tab_setup, Res.drawable.ic_tune_filled, Res.drawable.ic_tune),
}

/**
 * The tabs a build should show.
 *
 * The hero Fix tab ([AppTab.PLAYGROUND]) is always first in every build; [showDeveloperTools] gates
 * developer-only benchmark and RAM tools inside it rather than hiding the editor.
 * [hasAssistantSetup] adds the Android-only floating assistant Setup tab.
 */
fun visibleAppTabs(hasAssistantSetup: Boolean, showDeveloperTools: Boolean = false): List<AppTab> =
  AppTab.entries.filter { it != AppTab.SETUP || hasAssistantSetup }

/** The tab the app opens on: always the focused Hero Fix tab. */
fun defaultAppTab(showDeveloperTools: Boolean = false): AppTab = AppTab.PLAYGROUND
