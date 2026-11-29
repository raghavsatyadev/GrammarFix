@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.engine.ToneCheck
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_close_filled
import grammarfix.composeapp.generated.resources.ic_delete_outline_filled
import grammarfix.composeapp.generated.resources.ic_undo_filled
import grammarfix.composeapp.generated.resources.ic_warning_filled
import grammarfix.composeapp.generated.resources.overlay_accept_one
import grammarfix.composeapp.generated.resources.overlay_bubble_tap
import grammarfix.composeapp.generated.resources.overlay_checking
import grammarfix.composeapp.generated.resources.overlay_close_assistant
import grammarfix.composeapp.generated.resources.overlay_dismiss
import grammarfix.composeapp.generated.resources.overlay_listening
import grammarfix.composeapp.generated.resources.overlay_model_unavailable
import grammarfix.composeapp.generated.resources.overlay_open_sheet
import grammarfix.composeapp.generated.resources.overlay_undo
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The floating assistant: a bubble that becomes a pill when there is something to fix, and opens
 * into a sheet docked above the keyboard where the fixes are reviewed one at a time.
 *
 * Only the collapsed forms are draggable. The sheet is anchored to the bottom of the screen by the
 * host, so there is nowhere for it to be dragged to, and a drag there would fight the buttons.
 * Styled by [AppTheme] so it matches the app.
 *
 * [tone] is the tone detector's latest read (#32) and [autoDetectTone] the "Detect tone while
 * typing" setting; together they decide what the docked sheets say about the tone (see
 * [toneStripState]).
 */
@Composable
fun SuggestionOverlay(
  state: SuggestionOverlayState,
  actions: SuggestionOverlayActions,
  darkTheme: Boolean = true,
  tone: ToneCheck? = null,
  autoDetectTone: Boolean = false,
  canUndo: Boolean = false,
) {
  AppTheme(darkTheme = darkTheme) {
    val docked = state.isDocked
    val dragModifier =
      if (docked) Modifier
      else
        Modifier.pointerInput(actions) {
          detectDragGestures(
            onDragStart = { actions.onDragStart() },
            onDragEnd = { actions.onDragEnd() },
            onDragCancel = { actions.onDragCancel() },
          ) { change, amount ->
            change.consume()
            actions.onDrag(amount)
          }
        }
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val slide = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    AnimatedContent(
      targetState = state,
      contentKey = { it::class to (it as? SuggestionOverlayState.Review)?.open },
      transitionSpec = {
        val sliding = targetState.isDocked || initialState.isDocked
        ContentTransform(
          // The sheet arrives from and leaves towards the screen edge it is docked against. A
          // short slide: the pill and the sheet are very different sizes, and a long one reads
          // as the overlay being slow rather than as it arriving.
          targetContentEnter =
            if (sliding) fadeIn(fade) + slideInVertically(slide) { it / 6 } else fadeIn(fade),
          initialContentExit =
            if (sliding) fadeOut(fade) + slideOutVertically(slide) { it / 6 } else fadeOut(fade),
          // No size animation. Every one of these transitions changes the overlay's size sharply
          // — a 340dp pill becomes a full-width sheet — and springing between the two is what
          // made opening the sheet feel slow. The size snaps; only opacity and offset animate.
          sizeTransform = null,
        )
      },
      // Room for the shadow, which the window would otherwise clip. A docked sheet has no gap to
      // leave: it is flush with the bottom and both side edges.
      modifier = dragModifier.padding(if (docked) 0.dp else 8.dp),
    ) { current ->
      // The text the tone line speaks for: the one the sheet shows, or for the all-clear sheet,
      // which shows none, the one the detector last saw.
      val toneText =
        when (current) {
          is SuggestionOverlayState.Review -> current.scopedText
          is SuggestionOverlayState.Rewrite -> current.original
          SuggestionOverlayState.AllClear -> tone?.text
          else -> null
        }
      val strip = toneStripState(tone, toneText, autoDetectTone)
      val onDetect: () -> Unit = { toneText?.let(actions.onDetectTone) }
      when (current) {
        SuggestionOverlayState.Idle -> IdleBubble(actions, canUndo)
        SuggestionOverlayState.Checking -> CheckingBubble(actions, canUndo)
        SuggestionOverlayState.Working -> WorkingSheet(actions)
        SuggestionOverlayState.AllClear -> AllClearSheet(actions, strip, onDetect, canUndo)
        is SuggestionOverlayState.Error -> ErrorPill(current.message)
        is SuggestionOverlayState.Review ->
          if (current.open) ReviewSheet(current, actions, strip, onDetect, canUndo)
          else ReviewPill(current, actions, canUndo)
        is SuggestionOverlayState.Rewrite -> RewritePanel(current, actions, strip, onDetect)
      }
    }
  }
}

/** Diameter of the small, see-through bubble that waits while there is nothing to fix. */
private val SmallBubbleDiameter: Dp = 32.dp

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
private fun IdleBubble(actions: SuggestionOverlayActions, canUndo: Boolean) {
  val openLabel = stringResource(Res.string.overlay_bubble_tap)
  Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(
      onClick = actions.onBubbleTap,
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      shadowElevation = 2.dp,
      // `Surface(onClick)` already reports a button; this names what the button does.
      modifier =
        Modifier.graphicsLayer { alpha = IdleBubbleAlpha }
          .semantics { onClick(label = openLabel, action = null) },
    ) {
      Box(Modifier.size(SmallBubbleDiameter), contentAlignment = Alignment.Center) {
        Icon(
          vectorResource(Res.drawable.ic_auto_fix_high_filled),
          contentDescription = stringResource(Res.string.overlay_listening),
          modifier = Modifier.size(18.dp),
        )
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
private fun CheckingBubble(actions: SuggestionOverlayActions, canUndo: Boolean) {
  val checking = stringResource(Res.string.overlay_checking)
  Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      shadowElevation = 2.dp,
      modifier = Modifier.semantics { contentDescription = checking },
    ) {
      Box(Modifier.size(SmallBubbleDiameter), contentAlignment = Alignment.Center) {
        LoadingIndicator(
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(28.dp),
        )
      }
    }
    if (canUndo) UndoChip(actions)
  }
}

/** Undo for the collapsed forms: a small round button beside the bubble or pill. */
@Composable
private fun UndoChip(actions: SuggestionOverlayActions) {
  Spacer(Modifier.width(6.dp))
  Surface(
    onClick = actions.onUndo,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shadowElevation = 4.dp,
  ) {
    Box(Modifier.size(SmallBubbleDiameter), contentAlignment = Alignment.Center) {
      Icon(
        vectorResource(Res.drawable.ic_undo_filled),
        contentDescription = stringResource(Res.string.overlay_undo),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

/**
 * Collapsed state: there are fixes. The count opens the sheet with all of them; beside it is one
 * fix at a time — what it puts in — which a tap accepts, and a bin that dismisses it. Each one
 * handled brings the next into view.
 */
@Composable
private fun ReviewPill(
  state: SuggestionOverlayState.Review,
  actions: SuggestionOverlayActions,
  canUndo: Boolean,
) {
  val suggestion = state.current ?: return
  val openLabel = stringResource(Res.string.overlay_open_sheet)
  val acceptLabel = stringResource(Res.string.overlay_accept_one)
  Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      contentColor = MaterialTheme.colorScheme.onSurface,
      shadowElevation = 8.dp,
      modifier = Modifier.widthIn(max = 300.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(4.dp),
      ) {
        Surface(
          onClick = actions.onOpenSheet,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError,
          modifier = Modifier.semantics { onClick(label = openLabel, action = null) },
        ) {
          Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Text(
              text = state.items.size.toString(),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Surface(
          onClick = { actions.onAccept(state.index) },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier =
            Modifier.weight(1f, fill = false).semantics {
              onClick(label = acceptLabel, action = null)
            },
        ) {
          Column(Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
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
                if (suggestion.replacement.isEmpty()) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(
          shapes = IconButtonDefaults.shapes(),
          onClick = { actions.onDismiss(state.index) },
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            vectorResource(Res.drawable.ic_delete_outline_filled),
            contentDescription = stringResource(Res.string.overlay_dismiss),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
    if (canUndo) UndoChip(actions)
  }
}

/** Diameter of the drop-to-close target. */
val DismissTargetDiameter: Dp = 64.dp

/** Gap between the bottom of the screen and the bottom of the close target. */
val DismissTargetBottomMargin: Dp = 56.dp

/** How much the target grows once it has caught the overlay. */
private const val DismissTargetArmedScale = 1.25f

/**
 * Room reserved around the resting circle for the armed growth and its shadow.
 *
 * The growth is a `graphicsLayer` scale, which draws larger without laying out larger, so the
 * host's wrap-content window would otherwise be measured for the resting circle and clip the grown
 * one. [DismissTarget] takes this back out of its bottom padding, so reserving it leaves the
 * target's centre exactly where [DismissTargetBottomMargin] puts it and the drop geometry in
 * `DragToDismiss` unchanged.
 */
private val DismissTargetArmedOverflow: Dp =
  DismissTargetDiameter * (DismissTargetArmedScale - 1f) / 2f + 8.dp

/**
 * How near the target's centre the dragged overlay's centre has to come before the target catches
 * it. Deliberately wider than the target itself: the finger covers the bubble, so the drop has to
 * forgive aim.
 */
val DismissTargetCaptureRadius: Dp = 96.dp

/**
 * The drop-to-close target (issue #22), shown at the bottom of the screen for as long as the
 * overlay is being dragged. [armed] means the overlay has been caught by it, so letting go now
 * closes the assistant — the target grows and turns red to say so before the user commits.
 *
 * The host draws this in its own full-width, untouchable window: the overlay's own window only
 * wraps the bubble, so it cannot reach the bottom of the screen.
 */
@Composable
fun DismissTarget(armed: Boolean, darkTheme: Boolean = true) {
  AppTheme(darkTheme = darkTheme) {
    val scale by
      animateFloatAsState(
        targetValue = if (armed) DismissTargetArmedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
      )
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(bottom = DismissTargetBottomMargin - DismissTargetArmedOverflow),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        Modifier.size(DismissTargetDiameter + DismissTargetArmedOverflow * 2),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = CircleShape,
          color =
            if (armed) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.surfaceContainerHighest,
          contentColor =
            if (armed) MaterialTheme.colorScheme.onError
            else MaterialTheme.colorScheme.onSurfaceVariant,
          shadowElevation = 8.dp,
          modifier =
            Modifier.size(DismissTargetDiameter).graphicsLayer {
              scaleX = scale
              scaleY = scale
            },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              vectorResource(Res.drawable.ic_close_filled),
              contentDescription = stringResource(Res.string.overlay_close_assistant),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ErrorPill(message: String) {
  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.errorContainer,
    contentColor = MaterialTheme.colorScheme.onErrorContainer,
    shadowElevation = 8.dp,
    modifier = Modifier.widthIn(max = 340.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      Icon(vectorResource(Res.drawable.ic_warning_filled), contentDescription = null)
      Spacer(Modifier.width(12.dp))
      Column {
        Text(
          text = stringResource(Res.string.overlay_model_unavailable),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(text = message, style = MaterialTheme.typography.bodySmall, maxLines = 2)
      }
    }
  }
}
