package com.raghavsatyadev.grammarfix.ui.setup

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.data.ThemeMode
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import com.raghavsatyadev.grammarfix.library.support.theme.rememberThemeRevealTrigger
import com.raghavsatyadev.grammarfix.ui.components.SectionCard
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_contrast_filled
import grammarfix.composeapp.generated.resources.theme_dark
import grammarfix.composeapp.generated.resources.theme_follow_phone
import grammarfix.composeapp.generated.resources.theme_light
import grammarfix.composeapp.generated.resources.theme_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private val ThemeMode.label: StringResource
  get() =
    when (this) {
      ThemeMode.SYSTEM -> Res.string.theme_follow_phone
      ThemeMode.LIGHT -> Res.string.theme_light
      ThemeMode.DARK -> Res.string.theme_dark
    }

/**
 * Light, dark or follow phone, one row each. A pick that changes the colours uncovers them with a
 * circle from the picked row.
 */
@Composable
fun ThemeCard(selected: ThemeMode, onPick: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
  val systemDark = isSystemInDarkTheme()
  SectionCard(
    title = stringResource(Res.string.theme_title),
    icon = vectorResource(Res.drawable.ic_contrast_filled),
    modifier = modifier,
  ) {
    Column(Modifier.selectableGroup()) {
      ThemeMode.entries.forEach { mode ->
        val reveal = rememberThemeRevealTrigger()
        Row(
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
              selected = mode == selected,
              role = Role.RadioButton,
            ) {
              if (mode != selected) reveal.run(mode.isDark(systemDark)) { onPick(mode) }
            },
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RadioButton(selected = mode == selected, onClick = null, modifier = reveal.modifier)
          Text(
            text = stringResource(mode.label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 16.dp),
          )
        }
      }
    }
  }
}

@Preview
@Composable
private fun ThemeCardDarkPreview() {
  AppTheme(darkTheme = true) {
    var mode by remember { mutableStateOf(ThemeMode.DARK) }
    ThemeCard(selected = mode, onPick = { mode = it })
  }
}

@Preview
@Composable
private fun ThemeCardLightPreview() {
  AppTheme(darkTheme = false) {
    var mode by remember { mutableStateOf(ThemeMode.LIGHT) }
    ThemeCard(selected = mode, onPick = { mode = it })
  }
}
