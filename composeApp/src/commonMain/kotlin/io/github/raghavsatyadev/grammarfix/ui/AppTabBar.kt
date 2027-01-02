package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyDockItem
import io.github.raghavsatyadev.appkit.energy.EnergyFloatingDock
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyNavRail
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Window width from which the tabs move to a side rail (Material's medium width class). */
internal val WideLayoutMinWidth = 600.dp

@Composable
private fun dockItemsFor(tabs: List<AppTab>): List<EnergyDockItem> {
  val appHue = LocalAppEnergyHue.current
  return tabs.map { tab ->
    val title = stringResource(tab.title)
    val hue =
      when (tab) {
        AppTab.PLAYGROUND -> appHue
        AppTab.TONES -> EnergyHue.Violet
        AppTab.MODEL -> EnergyHue.Aqua
        AppTab.INSIGHTS -> EnergyHue.Emerald
        AppTab.SETUP -> EnergyHue.Gold
      }
    EnergyDockItem(
      label = title,
      hue = hue,
      icon = { isSelected ->
        Icon(
          imageVector = vectorResource(if (isSelected) tab.selectedIcon else tab.icon),
          contentDescription = null,
        )
      },
    )
  }
}

/** The tabs as a Borealis smoked-glass side rail, for wide windows. */
@Composable
internal fun TabRail(tabs: List<AppTab>, selected: AppTab, onSelect: (AppTab) -> Unit) {
  val items = dockItemsFor(tabs)
  val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
  EnergyNavRail(
    items = items,
    selectedIndex = selectedIndex,
    onSelect = { onSelect(tabs[it]) },
    expanded = false,
  )
}

/** Borealis smoked-glass floating spectral dock for phones. */
@Composable
internal fun FloatingTabBar(
  tabs: List<AppTab>,
  selected: AppTab,
  onSelect: (AppTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val items = dockItemsFor(tabs)
  val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
  EnergyFloatingDock(
    items = items,
    selectedIndex = selectedIndex,
    onSelect = { onSelect(tabs[it]) },
    modifier = modifier,
    showLabels = true,
  )
}
