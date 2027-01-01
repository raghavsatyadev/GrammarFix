@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.overlay_brand
import grammarfix.composeapp.generated.resources.overlay_close_sheet
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Placeholder skeleton bar shared by loading overlay sheets. */
@Composable
internal fun SkeletonBar(widthFraction: Float, height: Dp = 14.dp) {
  Box(
    modifier =
      Modifier.fillMaxWidth(widthFraction)
        .height(height)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
  )
}

/**
 * The room a docked sheet takes at the bottom of the screen. The host sets it to the keyboard the
 * sheet stands in for, so the sheet covers the keyboard's exact place and the screen above does not
 * move.
 *
 * [minHeight] is the keyboard's height, navigation bar included. [bottomInset] is the navigation
 * bar, which the sheet now covers and must keep its content clear of. Both are zero when no
 * keyboard was seen, or when the keyboard is up below the sheet.
 */
@Immutable
data class DockSpace(
  val minHeight: Dp = 0.dp,
  val bottomInset: Dp = 0.dp,
  val maxHeight: Dp = Dp.Unspecified,
)

val LocalDockSpace = staticCompositionLocalOf { DockSpace() }

/**
 * The frame every overlay panel shares: a grab handle, a row carrying the app's name and whatever
 * [header] actions the panel needs, a divider, and the panel's own [content].
 *
 * Only the top corners are rounded: the host docks this against the bottom edge of the screen.
 *
 * The handle and header row close the panel through [onDismiss]: drag them down past
 * [SheetDismissDistance] or fling them down, or tap the handle. A shorter drag springs back. Only
 * the top part listens, so a scrolling list in [content] never closes the panel by mistake.
 */
@Composable
internal fun OverlaySheet(
  header: @Composable RowScope.() -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val scope = rememberCoroutineScope()
  val offset = remember { Animatable(0f) }
  var heightPx by remember { mutableIntStateOf(0) }
  val density = LocalDensity.current
  val dismissPx = with(density) { SheetDismissDistance.toPx() }
  val flingPx = with(density) { SheetDismissVelocity.toPx() }
  val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
  // Slides the sheet off the bottom edge first, so it leaves the way the finger sent it.
  val slideAway: () -> Unit = {
    scope.launch {
      offset.animateTo(heightPx.toFloat(), spring)
      onDismiss()
      offset.snapTo(0f)
    }
  }
  val dragState = rememberDraggableState { delta ->
    scope.launch { offset.snapTo((offset.value + delta).coerceAtLeast(0f)) }
  }
  val closeLabel = stringResource(Res.string.overlay_close_sheet)
  val space = LocalDockSpace.current

  val appHue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  GlassPanel(
    shape =
      RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
    hue = appHue,
    glow = { 0.55f },
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = space.minHeight, max = space.maxHeight)
        .onSizeChanged { heightPx = it.height }
        .graphicsLayer { translationY = offset.value },
  ) {
    Column(Modifier.padding(bottom = space.bottomInset)) {
      Column(
        Modifier.draggable(
          state = dragState,
          orientation = Orientation.Vertical,
          onDragStopped = { velocity ->
            if (offset.value > dismissPx || velocity > flingPx) slideAway()
            else offset.animateTo(0f, spring)
          },
        )
      ) {
        Box(
          Modifier.fillMaxWidth()
            .clickable(onClickLabel = closeLabel, role = Role.Button, onClick = slideAway)
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            Modifier.size(width = 32.dp, height = 4.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.outlineVariant)
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, bottom = 4.dp),
        ) {
          Icon(
            vectorResource(Res.drawable.ic_auto_fix_high_filled),
            contentDescription = null,
            tint = if (dark) appHue.darkInk else appHue.ink,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(Res.string.overlay_brand),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
          )
          header()
        }
      }

      EnergyDivider()

      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier.weight(1f, fill = false)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        content = content,
      )
    }
  }
}

/** How far the handle has to be dragged down before letting go closes the sheet. */
private val SheetDismissDistance = 64.dp

/** A downward fling at least this fast closes the sheet however short the drag was, per second. */
private val SheetDismissVelocity = 800.dp
