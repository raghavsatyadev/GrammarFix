@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_accept_all
import grammarfix.composeapp.generated.resources.ic_arrow_forward_filled
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.no_issues
import grammarfix.composeapp.generated.resources.overlay_accept
import grammarfix.composeapp.generated.resources.overlay_kind_add
import grammarfix.composeapp.generated.resources.overlay_kind_remove
import grammarfix.composeapp.generated.resources.overlay_kind_replace
import grammarfix.composeapp.generated.resources.suggestions_count_cd
import grammarfix.composeapp.generated.resources.suggestions_title
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.grammarfix.engine.SuggestionKind
import io.github.raghavsatyadev.grammarfix.engine.TextSuggestion
import io.github.raghavsatyadev.grammarfix.engine.kind
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
internal fun SuggestionsCard(
  suggestions: List<TextSuggestion>,
  onAccept: (Int) -> Unit,
  onAcceptAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(Res.string.suggestions_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      if (suggestions.isEmpty()) {
        StatusPill(stringResource(Res.string.no_issues), StatusTone.POSITIVE)
      } else {
        val suggestionsDescription =
          pluralStringResource(Res.plurals.suggestions_count_cd, suggestions.size, suggestions.size)
        StatusPill(
          text = suggestions.size.toString(),
          tone = StatusTone.NEGATIVE,
          modifier =
            Modifier.semantics(mergeDescendants = true) {
              contentDescription = suggestionsDescription
            },
        )
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      suggestions.forEachIndexed { index, suggestion ->
        SuggestionRow(
          suggestion = suggestion,
          shape = segmentedItemShape(index = index, count = suggestions.size),
          onAccept = { onAccept(index) },
        )
      }
    }

    if (suggestions.size > 1) {
      FilledTonalButton(
        shapes = ButtonDefaults.shapes(),
        onClick = onAcceptAll,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(Res.string.action_accept_all))
      }
    }
  }
}

private fun segmentedItemShape(index: Int, count: Int): Shape {
  val outer = 24.dp
  val inner = 6.dp
  return when {
    count <= 1 -> RoundedCornerShape(outer)
    index == 0 ->
      RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
    index == count - 1 ->
      RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
    else -> RoundedCornerShape(inner)
  }
}

@Composable
private fun SuggestionRow(suggestion: TextSuggestion, shape: Shape, onAccept: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  Surface(
    shape = shape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text =
            when (suggestion.kind) {
              SuggestionKind.ADD -> stringResource(Res.string.overlay_kind_add)
              SuggestionKind.REMOVE -> stringResource(Res.string.overlay_kind_remove)
              SuggestionKind.REPLACE ->
                stringResource(Res.string.overlay_kind_replace, suggestion.original)
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
          itemVerticalAlignment = Alignment.CenterVertically,
        ) {
          if (suggestion.kind != SuggestionKind.ADD) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
            ) {
              Text(
                text = suggestion.original,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (suggestion.kind == SuggestionKind.REPLACE) {
            Icon(
              vectorResource(Res.drawable.ic_arrow_forward_filled),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          }
          if (suggestion.kind != SuggestionKind.REMOVE) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            ) {
              Text(
                text = suggestion.replacement,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
      }
      val acceptLabel = stringResource(Res.string.overlay_accept)
      IconTooltip(acceptLabel) {
        FilledTonalIconButton(
          shapes = IconButtonDefaults.shapes(),
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onAccept()
          },
        ) {
          Icon(vectorResource(Res.drawable.ic_check_filled), contentDescription = acceptLabel)
        }
      }
    }
  }
}
