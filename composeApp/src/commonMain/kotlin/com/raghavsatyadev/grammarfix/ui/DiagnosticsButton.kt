@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.raghavsatyadev.grammarfix.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.diagnostics_and_feedback
import grammarfix.composeapp.generated.resources.diagnostics_close
import grammarfix.composeapp.generated.resources.ic_bug_report_filled
import io.github.raghavsatyadev.diagnostics.ui.DiagnosticsSettingsSection
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Opens the opt-in diagnostics switch and the bug report entry point. */
@Composable
fun DiagnosticsButton(modifier: Modifier = Modifier) {
  var open by remember { mutableStateOf(false) }
  val label = stringResource(Res.string.diagnostics_and_feedback)
  IconButton(
    onClick = { open = true },
    modifier = modifier,
    shapes = IconButtonDefaults.shapes(),
  ) {
    Icon(painter = painterResource(Res.drawable.ic_bug_report_filled), contentDescription = label)
  }
  if (open) {
    AlertDialog(
      onDismissRequest = { open = false },
      confirmButton = {
        TextButton(onClick = { open = false }) {
          Text(stringResource(Res.string.diagnostics_close))
        }
      },
      text = { DiagnosticsSettingsSection() },
    )
  }
}

@Preview
@Composable
private fun DiagnosticsButtonDarkPreview() {
  AppTheme(darkTheme = true) { DiagnosticsButton() }
}

@Preview
@Composable
private fun DiagnosticsButtonLightPreview() {
  AppTheme(darkTheme = false) { DiagnosticsButton() }
}
