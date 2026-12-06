package com.raghavsatyadev.grammarfix.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_check_filled
import org.jetbrains.compose.resources.vectorResource

/**
 * Shows [text] as a plain tooltip over an icon-only control: on hover on desktop, on long-press on
 * Android. A null or blank [text] shows no tooltip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltip(text: String?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  // One tree either way, so a control that gains or loses its tooltip keeps its state.
  TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
    tooltip = { if (!text.isNullOrBlank()) PlainTooltip { Text(text) } },
    state = rememberTooltipState(),
    modifier = modifier,
    enableUserInput = !text.isNullOrBlank(),
    content = content,
  )
}

@Preview
@Composable
private fun IconTooltipPreview() {
  IconTooltip("Accept") {
    IconButton(onClick = {}) { Icon(vectorResource(Res.drawable.ic_check_filled), "Accept") }
  }
}
