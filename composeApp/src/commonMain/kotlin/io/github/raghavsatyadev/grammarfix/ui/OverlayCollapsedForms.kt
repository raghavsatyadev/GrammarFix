@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_delete_outline_filled
import grammarfix.composeapp.generated.resources.ic_undo_filled
import grammarfix.composeapp.generated.resources.ic_warning_filled
import grammarfix.composeapp.generated.resources.overlay_a11y_off_body
import grammarfix.composeapp.generated.resources.overlay_a11y_off_title
import grammarfix.composeapp.generated.resources.overlay_accept_one
import grammarfix.composeapp.generated.resources.overlay_bubble_tap
import grammarfix.composeapp.generated.resources.overlay_checking
import grammarfix.composeapp.generated.resources.overlay_dismiss
import grammarfix.composeapp.generated.resources.overlay_listening
import grammarfix.composeapp.generated.resources.overlay_model_unavailable
import grammarfix.composeapp.generated.resources.overlay_open_sheet
import grammarfix.composeapp.generated.resources.overlay_undo
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.OnEnergy
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Diameter of the small, see-through bubble that waits while there is nothing to fix. */
private val SmallBubbleDiameter: Dp = 32.dp

/** Minimum accessible touch target size for overlay controls. */
private val MinTouchTarget: Dp = 48.dp

/** How see-through the waiting bubble is, so it stays out of the way of the app beneath. */
private const val IdleBubbleAlpha = 0.55f

/**
 * Nothing to suggest, so the bubble shrinks to a small, see-through target that stays out of the
 * way. A tap offers the next useful thing: rewriting the text, or — with no field at all — a
 * shortcut into the app ([SuggestionOverlayActions.onBubbleTap]). A drag past touch slop is
 * consumed by the overlay's own drag handler, which cancels the press, so moving the bubble never
 * does either.
 */
@Composable
internal fun IdleBubble(actions: SuggestionOverlayActions, canUndo: Boolean) {
  val openLabel = stringResource(Res.string.overlay_bubble_tap)
  val hue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(MinTouchTarget)
          .clickable(onClickLabel = openLabel, role = Role.Button, onClick = actions.onBubbleTap),
    ) {
      GlassPanel(
        shape = CircleShape,
        hue = hue,
        glow = { 0.55f },
        modifier = Modifier.size(SmallBubbleDiameter).graphicsLayer { alpha = IdleBubbleAlpha },
      ) {
        Box(Modifier.size(SmallBubbleDiameter), contentAlignment = Alignment.Center) {
          Icon(
            vectorResource(Res.drawable.ic_auto_fix_high_filled),
            contentDescription = stringResource(Res.string.overlay_listening),
            tint = if (dark) hue.darkInk else hue.ink,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
    if (canUndo) UndoChip(actions)
  }
}

/**
 * The user typed and the model is checking the text: the same small target, turned into an
 * expressive loading indicator. It only grows into the pill once there is something to fix.
 */
@Composable
internal fun CheckingBubble(actions: SuggestionOverlayActions, canUndo: Boolean) {
  val checking = stringResource(Res.string.overlay_checking)
  val hue = LocalAppEnergyHue.current
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(MinTouchTarget)) {
      GlassPanel(
        shape = CircleShape,
        hue = hue,
        glow = { 0.75f },
        modifier = Modifier.size(SmallBubbleDiameter).semantics { contentDescription = checking },
      ) {
        Box(Modifier.size(SmallBubbleDiameter), contentAlignment = Alignment.Center) {
          EnergyOpenRing(size = 24.dp, strokeWidth = 2.5.dp, hue = hue)
        }
      }
    }
    if (canUndo) UndoChip(actions)
  }
}

/** Undo for the collapsed forms: a small round button beside the bubble or pill. */
@Composable
private fun UndoChip(actions: SuggestionOverlayActions) {
  val undoLabel = stringResource(Res.string.overlay_undo)
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.size(MinTouchTarget)
        .clickable(onClickLabel = undoLabel, role = Role.Button, onClick = actions.onUndo),
  ) {
    GlassPanel(shape = CircleShape, modifier = Modifier.size(SmallBubbleDiameter)) {
      Box(Modifier.size(SmallBubbleDiameter), contentAlignment = Alignment.Center) {
        Icon(
          vectorResource(Res.drawable.ic_undo_filled),
          contentDescription = undoLabel,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

/**
 * Collapsed state: there are fixes. The count opens the sheet with all of them; beside it is one
 * fix at a time — what it puts in — which a tap accepts, and a bin that dismisses it. Each one
 * handled brings the next into view.
 */
@Composable
internal fun ReviewPill(
  state: SuggestionOverlayState.Review,
  actions: SuggestionOverlayActions,
  canUndo: Boolean,
) {
  val suggestion = state.current ?: return
  val openLabel = stringResource(Res.string.overlay_open_sheet)
  val acceptLabel = stringResource(Res.string.overlay_accept_one)
  val hue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  Row(verticalAlignment = Alignment.CenterVertically) {
    GlassPanel(
      shape = CircleShape,
      hue = hue,
      glow = { 0.65f },
      modifier = Modifier.widthIn(max = 300.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(4.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(MinTouchTarget)
              .clickable(
                onClickLabel = openLabel,
                role = Role.Button,
                onClick = actions.onOpenSheet,
              ),
        ) {
          Box(
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(Brush.linearGradient(EnergyHue.Coral.fill())),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = state.items.size.toString(),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = OnEnergy,
            )
          }
        }
        Column(
          Modifier.weight(1f, fill = false)
            .clip(CircleShape)
            .clickable(onClick = { actions.onAccept(state.index) })
            .semantics { onClick(label = acceptLabel, action = null) }
            .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
          Text(
            text = suggestion.label(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = suggestion.replacement.ifEmpty { suggestion.original },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color =
              if (suggestion.replacement.isEmpty())
                (if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink)
              else (if (dark) hue.darkInk else hue.ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        val dismissLabel = stringResource(Res.string.overlay_dismiss)
        IconTooltip(dismissLabel) {
          EnergyIconButton(onClick = { actions.onDismiss(state.index) }, hue = hue) {
            Icon(
              vectorResource(Res.drawable.ic_delete_outline_filled),
              contentDescription = dismissLabel,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
    if (canUndo) UndoChip(actions)
  }
}

@Composable
internal fun ErrorPill(message: String) {
  WarningPill(title = stringResource(Res.string.overlay_model_unavailable), message = message)
}

/** Checking has stopped because the accessibility service is off. A tap opens its settings. */
@Composable
internal fun AccessibilityOffPill(actions: SuggestionOverlayActions) {
  WarningPill(
    title = stringResource(Res.string.overlay_a11y_off_title),
    message = stringResource(Res.string.overlay_a11y_off_body),
    onClick = actions.onBubbleTap,
  )
}

@Composable
private fun WarningPill(title: String, message: String, onClick: (() -> Unit)? = null) {
  val dark = isDarkEnergy
  val click =
    if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
  GlassPanel(
    shape = CircleShape,
    hue = EnergyHue.Coral,
    glow = { 0.8f },
    modifier = Modifier.widthIn(max = 340.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = click.padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      Icon(
        vectorResource(Res.drawable.ic_warning_filled),
        contentDescription = null,
        tint = if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink,
      )
      Spacer(Modifier.width(12.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(text = message, style = MaterialTheme.typography.bodySmall, maxLines = 2)
      }
    }
  }
}
