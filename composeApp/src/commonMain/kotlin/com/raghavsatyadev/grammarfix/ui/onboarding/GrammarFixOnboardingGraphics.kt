package com.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Animated before->after text-diff Canvas graphic: a warm editorial card where a luminous scan
 * sweep transforms error-tinted typo spans into crisp primary-tinted fixes.
 */
@Composable
internal fun BeforeAfterDiffGraphic(modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val phase = rememberOnboardingPhase(durationMillis = 3200, label = "diffSweep")

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cardW = w * 0.84f
    val cardH = h * 0.72f
    val left = (w - cardW) / 2f
    val top = (h - cardH) / 2f
    val cr = CornerRadius(20.dp.toPx())

    drawRoundRect(
      color = colors.surfaceContainerHighest.copy(alpha = 0.9f),
      topLeft = Offset(left, top),
      size = Size(cardW, cardH),
      cornerRadius = cr,
    )
    drawRoundRect(
      color = colors.outlineVariant.copy(alpha = 0.55f),
      topLeft = Offset(left, top),
      size = Size(cardW, cardH),
      cornerRadius = cr,
      style = Stroke(width = 1.5.dp.toPx()),
    )

    val sweepX = left + cardW * phase
    val rowYs = listOf(top + cardH * 0.28f, top + cardH * 0.52f, top + cardH * 0.76f)
    val lineH = 8.dp.toPx()

    rowYs.forEachIndexed { rowIdx, y ->
      val xStart = left + cardW * 0.10f
      val seg1W = cardW * (0.20f + rowIdx * 0.04f)
      val fixStart = xStart + seg1W + 10.dp.toPx()
      val fixW = cardW * (0.24f - rowIdx * 0.02f)
      val fixed = sweepX > fixStart + fixW * 0.35f

      drawLine(
        color = colors.onSurfaceVariant.copy(alpha = 0.35f),
        start = Offset(xStart, y),
        end = Offset(xStart + seg1W, y),
        strokeWidth = lineH,
        cap = StrokeCap.Round,
      )

      val pillColor = if (fixed) colors.primary else colors.error
      drawRoundRect(
        color = pillColor.copy(alpha = if (fixed) 0.24f else 0.22f),
        topLeft = Offset(fixStart - 4.dp.toPx(), y - 9.dp.toPx()),
        size = Size(fixW + 8.dp.toPx(), 18.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx()),
      )
      drawLine(
        color = pillColor,
        start = Offset(fixStart, y),
        end = Offset(fixStart + fixW, y),
        strokeWidth = lineH,
        cap = StrokeCap.Round,
      )

      val tailStart = fixStart + fixW + 12.dp.toPx()
      val tailEnd = (left + cardW * 0.90f).coerceAtLeast(tailStart + 10.dp.toPx())
      drawLine(
        color = colors.onSurfaceVariant.copy(alpha = 0.30f),
        start = Offset(tailStart, y),
        end = Offset(tailEnd, y),
        strokeWidth = lineH,
        cap = StrokeCap.Round,
      )
    }

    drawLine(
      brush =
        Brush.verticalGradient(
          colors =
            listOf(Color.Transparent, colors.primary.copy(alpha = 0.85f), Color.Transparent),
          startY = top,
          endY = top + cardH,
        ),
      start = Offset(sweepX, top + 8.dp.toPx()),
      end = Offset(sweepX, top + cardH - 8.dp.toPx()),
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )

    val badgeR = 14.dp.toPx()
    val badgeCenter = Offset(left + cardW - 6.dp.toPx(), top + 6.dp.toPx())
    drawCircle(color = colors.primary, radius = badgeR, center = badgeCenter)
    val checkPath =
      Path().apply {
        moveTo(badgeCenter.x - badgeR * 0.38f, badgeCenter.y + badgeR * 0.02f)
        lineTo(badgeCenter.x - badgeR * 0.08f, badgeCenter.y + badgeR * 0.32f)
        lineTo(badgeCenter.x + badgeR * 0.42f, badgeCenter.y - badgeR * 0.28f)
      }
    drawPath(
      path = checkPath,
      color = colors.onPrimary,
      style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

/**
 * Animated visual walkthrough graphic for the floating assistant: shows a chat bubble in another
 * app, a pulsing GrammarFix floating pill, and an inline rewrite popover snapping into place.
 */
@Composable
internal fun FloatingAssistantWalkthroughGraphic(modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val phase = rememberOnboardingPhase(durationMillis = 3400, label = "floatingWalkthrough")
  val popOpen = if (phase < 0.35f) 0f else ((phase - 0.35f) / 0.25f).coerceIn(0f, 1f)

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val phoneW = min(w * 0.62f, h * 0.88f)
    val phoneH = h * 0.84f
    val left = (w - phoneW) / 2f
    val top = (h - phoneH) / 2f

    drawRoundRect(
      color = colors.surfaceContainerHighest.copy(alpha = 0.92f),
      topLeft = Offset(left, top),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(24.dp.toPx()),
    )
    drawRoundRect(
      color = colors.outlineVariant.copy(alpha = 0.6f),
      topLeft = Offset(left, top),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(24.dp.toPx()),
      style = Stroke(width = 1.6.dp.toPx()),
    )

    val fieldLeft = left + phoneW * 0.10f
    val fieldTop = top + phoneH * 0.16f
    val fieldW = phoneW * 0.80f
    val fieldH = phoneH * 0.24f
    drawRoundRect(
      color = colors.surfaceContainerLow,
      topLeft = Offset(fieldLeft, fieldTop),
      size = Size(fieldW, fieldH),
      cornerRadius = CornerRadius(12.dp.toPx()),
    )
    drawLine(
      color = colors.onSurfaceVariant.copy(alpha = 0.4f),
      start = Offset(fieldLeft + 12.dp.toPx(), fieldTop + fieldH * 0.38f),
      end = Offset(fieldLeft + fieldW * 0.72f, fieldTop + fieldH * 0.38f),
      strokeWidth = 6.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = if (popOpen > 0.6f) colors.primary else colors.error,
      start = Offset(fieldLeft + 12.dp.toPx(), fieldTop + fieldH * 0.68f),
      end = Offset(fieldLeft + fieldW * 0.52f, fieldTop + fieldH * 0.68f),
      strokeWidth = 6.dp.toPx(),
      cap = StrokeCap.Round,
    )

    val bubbleCenter = Offset(left + phoneW - 4.dp.toPx(), top + phoneH * 0.42f)
    val pulseR = 18.dp.toPx() * (1f + 0.14f * sin(phase * 2f * PI.toFloat()))
    drawCircle(
      color = colors.primary.copy(alpha = 0.22f),
      radius = pulseR * 1.35f,
      center = bubbleCenter,
    )
    drawCircle(color = colors.primary, radius = 15.dp.toPx(), center = bubbleCenter)
    drawCircle(color = colors.onPrimary, radius = 4.dp.toPx(), center = bubbleCenter)

    if (popOpen > 0.05f) {
      val sheetTop = top + phoneH * (0.50f + (1f - popOpen) * 0.10f)
      val sheetH = phoneH * 0.36f
      drawRoundRect(
        color = colors.primaryContainer.copy(alpha = 0.94f * popOpen),
        topLeft = Offset(fieldLeft, sheetTop),
        size = Size(fieldW, sheetH),
        cornerRadius = CornerRadius(14.dp.toPx()),
      )
      drawLine(
        color = colors.onPrimaryContainer.copy(alpha = 0.85f * popOpen),
        start = Offset(fieldLeft + 12.dp.toPx(), sheetTop + sheetH * 0.34f),
        end = Offset(fieldLeft + fieldW * 0.78f, sheetTop + sheetH * 0.34f),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawRoundRect(
        color = colors.primary.copy(alpha = popOpen),
        topLeft = Offset(fieldLeft + fieldW * 0.56f, sheetTop + sheetH * 0.58f),
        size = Size(fieldW * 0.34f, sheetH * 0.26f),
        cornerRadius = CornerRadius(99.dp.toPx()),
      )
    }
  }
}

/**
 * Animated on-device local AI vault graphic: concentric shield rings surrounding a local neural
 * core with orbiting weight nodes, showing 100% offline llama.cpp privacy.
 */
@Composable
internal fun OfflineModelVaultGraphic(modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val phase = rememberOnboardingPhase(durationMillis = 4200, label = "offlineVault")

  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = min(size.width, size.height) * 0.42f

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(colors.primary.copy(alpha = 0.22f), Color.Transparent),
          center = Offset(cx, cy),
          radius = maxR * 1.15f,
        ),
      radius = maxR * 1.15f,
      center = Offset(cx, cy),
    )

    listOf(0.95f, 0.72f).forEachIndexed { idx, factor ->
      drawCircle(
        color = (if (idx == 0) colors.primary else colors.tertiary).copy(alpha = 0.28f),
        radius = maxR * factor,
        center = Offset(cx, cy),
        style = Stroke(width = 1.8.dp.toPx()),
      )
    }

    val nodeCount = 6
    for (i in 0 until nodeCount) {
      val angle = phase * 2f * PI.toFloat() + (i * 2f * PI.toFloat() / nodeCount)
      val nx = cx + cos(angle) * maxR * 0.72f
      val ny = cy + sin(angle) * maxR * 0.72f
      drawLine(
        color = colors.primary.copy(alpha = 0.22f),
        start = Offset(cx, cy),
        end = Offset(nx, ny),
        strokeWidth = 1.5.dp.toPx(),
      )
      drawCircle(
        color = if (i % 2 == 0) colors.primary else colors.tertiary,
        radius = 5.dp.toPx(),
        center = Offset(nx, ny),
      )
    }

    val coreSize = maxR * 0.56f
    drawRoundRect(
      color = colors.primaryContainer,
      topLeft = Offset(cx - coreSize / 2f, cy - coreSize / 2f),
      size = Size(coreSize, coreSize),
      cornerRadius = CornerRadius(14.dp.toPx()),
    )
    drawRoundRect(
      color = colors.primary,
      topLeft = Offset(cx - coreSize / 2f, cy - coreSize / 2f),
      size = Size(coreSize, coreSize),
      cornerRadius = CornerRadius(14.dp.toPx()),
      style = Stroke(width = 2.dp.toPx()),
    )

    val lockW = coreSize * 0.38f
    val lockH = coreSize * 0.30f
    drawRoundRect(
      color = colors.onPrimaryContainer,
      topLeft = Offset(cx - lockW / 2f, cy - lockH * 0.1f),
      size = Size(lockW, lockH),
      cornerRadius = CornerRadius(4.dp.toPx()),
    )
    drawArc(
      color = colors.onPrimaryContainer,
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(cx - lockW * 0.32f, cy - lockH * 0.72f),
      size = Size(lockW * 0.64f, lockH * 1.1f),
      style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun rememberOnboardingPhase(durationMillis: Int, label: String): Float {
  if (!animationsEnabled()) return 0.72f
  val transition = rememberInfiniteTransition(label = label)
  val value by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "${label}Phase",
    )
  return FastOutSlowInEasing.transform(value)
}

@Preview(name = "Onboarding canvas graphics dark", showBackground = true, widthDp = 380)
@Composable
private fun GrammarFixOnboardingGraphicsDarkPreview() {
  AppTheme(darkTheme = true) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BeforeAfterDiffGraphic(Modifier.size(110.dp))
        FloatingAssistantWalkthroughGraphic(Modifier.size(110.dp))
        OfflineModelVaultGraphic(Modifier.size(110.dp))
      }
    }
  }
}

@Preview(name = "Onboarding canvas graphics light", showBackground = true, widthDp = 380)
@Composable
private fun GrammarFixOnboardingGraphicsLightPreview() {
  AppTheme(darkTheme = false) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BeforeAfterDiffGraphic(Modifier.size(110.dp))
        FloatingAssistantWalkthroughGraphic(Modifier.size(110.dp))
        OfflineModelVaultGraphic(Modifier.size(110.dp))
      }
    }
  }
}
