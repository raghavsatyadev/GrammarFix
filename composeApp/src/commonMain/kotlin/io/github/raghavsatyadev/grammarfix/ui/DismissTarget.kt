@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_close_filled
import grammarfix.composeapp.generated.resources.overlay_close_assistant
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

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

@Preview(showBackground = true, widthDp = 240)
@Composable
private fun DismissTargetRestingDarkPreview() {
  DismissTarget(armed = false, darkTheme = true)
}

@Preview(showBackground = true, widthDp = 240)
@Composable
private fun DismissTargetArmedLightPreview() {
  DismissTarget(armed = true, darkTheme = false)
}
