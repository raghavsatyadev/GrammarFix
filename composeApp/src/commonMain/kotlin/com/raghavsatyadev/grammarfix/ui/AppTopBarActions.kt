@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.raghavsatyadev.grammarfix.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_rerun_setup_guide
import grammarfix.composeapp.generated.resources.action_settings
import grammarfix.composeapp.generated.resources.diagnostics_and_feedback
import grammarfix.composeapp.generated.resources.diagnostics_close
import grammarfix.composeapp.generated.resources.ic_auto_awesome_filled
import grammarfix.composeapp.generated.resources.ic_bug_report_filled
import grammarfix.composeapp.generated.resources.ic_tune
import grammarfix.composeapp.generated.resources.ic_tune_filled
import grammarfix.composeapp.generated.resources.tab_setup
import grammarfix.composeapp.generated.resources.theme_switch_to_dark
import grammarfix.composeapp.generated.resources.theme_switch_to_light
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsSettingsSection
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Standard M3E top-right actions for [GrammarFixApp]: Dark/Light [ExpressiveThemeToggleButton]
 * followed by the Settings/Setup entry.
 *
 * On Android hosts ([hasSetupTab] = true), tapping the trailing icon opens [AppTab.SETUP]. On
 * non-Android hosts where [AppTab.SETUP] is hidden, it opens a compact Settings menu exposing
 * Re-run Setup Guide and Diagnostics & Logs.
 */
@Composable
internal fun AppTopBarActions(
  hasSetupTab: Boolean,
  isSetupSelected: Boolean,
  themeMode: AppThemeMode,
  onThemeModeChange: (AppThemeMode) -> Unit,
  onOpenSetup: () -> Unit,
  onReplayOnboarding: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  var showDiagnostics by remember { mutableStateOf(false) }

  ExpressiveThemeToggleButton(
    mode = themeMode,
    onModeChange = onThemeModeChange,
    toLightLabel = stringResource(Res.string.theme_switch_to_light),
    toDarkLabel = stringResource(Res.string.theme_switch_to_dark),
  )

  if (hasSetupTab) {
    val setupLabel = stringResource(Res.string.tab_setup)
    TooltipBox(
      positionProvider =
        TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
      tooltip = { PlainTooltip { Text(setupLabel) } },
      state = rememberTooltipState(),
      modifier = Modifier.padding(end = 8.dp),
    ) {
      IconButton(onClick = onOpenSetup, shapes = IconButtonDefaults.shapes()) {
        Icon(
          imageVector =
            vectorResource(
              if (isSetupSelected) Res.drawable.ic_tune_filled else Res.drawable.ic_tune
            ),
          contentDescription = setupLabel,
        )
      }
    }
  } else {
    val settingsLabel = stringResource(Res.string.action_settings)
    Box(modifier = Modifier.padding(end = 8.dp)) {
      TooltipBox(
        positionProvider =
          TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(settingsLabel) } },
        state = rememberTooltipState(),
      ) {
        IconButton(onClick = { menuExpanded = true }, shapes = IconButtonDefaults.shapes()) {
          Icon(
            imageVector = vectorResource(Res.drawable.ic_tune),
            contentDescription = settingsLabel,
          )
        }
      }
      DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
        DropdownMenuItem(
          text = { Text(stringResource(Res.string.action_rerun_setup_guide)) },
          leadingIcon = {
            Icon(
              imageVector = vectorResource(Res.drawable.ic_auto_awesome_filled),
              contentDescription = null,
            )
          },
          onClick = {
            menuExpanded = false
            onReplayOnboarding()
          },
        )
        DropdownMenuItem(
          text = { Text(stringResource(Res.string.diagnostics_and_feedback)) },
          leadingIcon = {
            Icon(
              imageVector = vectorResource(Res.drawable.ic_bug_report_filled),
              contentDescription = null,
            )
          },
          onClick = {
            menuExpanded = false
            showDiagnostics = true
          },
        )
      }
    }
  }

  if (showDiagnostics) {
    AlertDialog(
      onDismissRequest = { showDiagnostics = false },
      confirmButton = {
        TextButton(onClick = { showDiagnostics = false }) {
          Text(stringResource(Res.string.diagnostics_close))
        }
      },
      text = { DiagnosticsSettingsSection() },
    )
  }
}

@Preview(name = "Top bar actions Android dark", showBackground = true)
@Composable
private fun AppTopBarActionsAndroidDarkPreview() {
  AppTheme(darkTheme = true) {
    Surface {
      Row(verticalAlignment = Alignment.CenterVertically) {
        AppTopBarActions(
          hasSetupTab = true,
          isSetupSelected = false,
          themeMode = AppThemeMode.DARK,
          onThemeModeChange = {},
          onOpenSetup = {},
          onReplayOnboarding = {},
        )
      }
    }
  }
}

@Preview(name = "Top bar actions Desktop light", showBackground = true)
@Composable
private fun AppTopBarActionsDesktopLightPreview() {
  AppTheme(darkTheme = false) {
    Surface {
      Row(verticalAlignment = Alignment.CenterVertically) {
        AppTopBarActions(
          hasSetupTab = false,
          isSetupSelected = false,
          themeMode = AppThemeMode.LIGHT,
          onThemeModeChange = {},
          onOpenSetup = {},
          onReplayOnboarding = {},
        )
      }
    }
  }
}
