@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Window width from which the tabs move to a side rail (Material's medium width class). */
internal val WideLayoutMinWidth = 600.dp

/** The tabs as an M3 Expressive side rail, for wide windows. */
@Composable
internal fun TabRail(tabs: List<AppTab>, selected: AppTab, onSelect: (AppTab) -> Unit) {
  WideNavigationRail {
    tabs.forEach { tab ->
      val isSelected = tab == selected
      WideNavigationRailItem(
        selected = isSelected,
        onClick = { onSelect(tab) },
        icon = {
          Icon(
            vectorResource(if (isSelected) tab.selectedIcon else tab.icon),
            contentDescription = null,
          )
        },
        label = { Text(stringResource(tab.title)) },
        railExpanded = false,
      )
    }
  }
}

/**
 * M3 Expressive floating tab bar: a pill that floats above the content; the selected tab expands
 * into a tonal pill with its label, the others show only their icon.
 */
@Composable
internal fun FloatingTabBar(tabs: List<AppTab>, selected: AppTab, onSelect: (AppTab) -> Unit) {
  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    shadowElevation = 6.dp,
  ) {
    val scroll = rememberScrollState()
    Row(
      modifier = Modifier.horizontalScroll(scroll).padding(6.dp).selectableGroup(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val isSelected = tab == selected
        val container by
          animateColorAsState(
            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
          )
        val content by
          animateColorAsState(
            targetValue =
              if (isSelected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
          )
        val title = stringResource(tab.title)
        val bringIntoView = remember { BringIntoViewRequester() }
        // The label grows as the tab is selected: keep following it until the bar stops growing.
        if (isSelected) LaunchedEffect(scroll.maxValue) { bringIntoView.bringIntoView() }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.bringIntoViewRequester(bringIntoView)
              .heightIn(min = 48.dp)
              .clip(CircleShape)
              .background(container)
              .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
              .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
          Icon(
            imageVector = vectorResource(if (isSelected) tab.selectedIcon else tab.icon),
            contentDescription = if (isSelected) null else title,
            tint = content,
          )
          AnimatedVisibility(
            visible = isSelected,
            enter = expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
            exit = shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = content,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 6.dp).widthIn(max = 160.dp),
            )
          }
        }
      }
    }
  }
}
