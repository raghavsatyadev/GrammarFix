package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Shifts [this] colour's hue by [hueDeltaDegrees] (±10–20° toward warmer/brighter neighbours) and
 * adjusts lightness by [lightnessDelta], avoiding flat chalky linear tint ramps.
 */
internal fun Color.shiftHueLuminance(
  hueDeltaDegrees: Float,
  lightnessDelta: Float = 0f,
  saturationDelta: Float = 0f,
): Color {
  val r = red
  val g = green
  val b = blue
  val maxC = max(r, max(g, b))
  val minC = min(r, min(g, b))
  val delta = maxC - minC
  var h =
    when {
      delta == 0f -> 0f
      maxC == r -> 60f * (((g - b) / delta) % 6f)
      maxC == g -> 60f * (((b - r) / delta) + 2f)
      else -> 60f * (((r - g) / delta) + 4f)
    }
  if (h < 0f) h += 360f
  val l = ((maxC + minC) / 2f + lightnessDelta).coerceIn(0.05f, 0.96f)
  val sBase = if (delta == 0f) 0f else delta / (1f - abs(2f * ((maxC + minC) / 2f) - 1f))
  val s = (sBase + saturationDelta).coerceIn(0f, 1f)
  val hNew = ((h + hueDeltaDegrees) % 360f + 360f) % 360f

  val c = (1f - abs(2f * l - 1f)) * s
  val x = c * (1f - abs((hNew / 60f) % 2f - 1f))
  val m = l - c / 2f
  val (r1, g1, b1) =
    when {
      hNew < 60f -> Triple(c, x, 0f)
      hNew < 120f -> Triple(x, c, 0f)
      hNew < 180f -> Triple(0f, c, x)
      hNew < 240f -> Triple(0f, x, c)
      hNew < 300f -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }
  return Color(
    red = (r1 + m).coerceIn(0f, 1f),
    green = (g1 + m).coerceIn(0f, 1f),
    blue = (b1 + m).coerceIn(0f, 1f),
    alpha = alpha,
  )
}

/**
 * Ambient luminous writing canvas: at rest, renders a calm translucent "1 + 1 = 3" hue-shifted warm
 * wash derived from the app's own domain seed; while [isReasoning] is true, sweeps a soft luminous
 * border around the canvas (static tinted rim when [animationsEnabled] is false).
 */
internal fun Modifier.luminousWritingCanvas(
  isReasoning: Boolean,
  cornerRadius: Dp = 28.dp,
  animationsEnabled: Boolean = true,
): Modifier = composed {
  val primary = MaterialTheme.colorScheme.primary
  val tertiary = MaterialTheme.colorScheme.tertiary
  val warmNeighbor = primary.shiftHueLuminance(hueDeltaDegrees = 16f, lightnessDelta = 0.08f)
  val deepNeighbor = tertiary.shiftHueLuminance(hueDeltaDegrees = -14f, lightnessDelta = 0.04f)

  val phase =
    if (isReasoning && animationsEnabled) {
      val transition = rememberInfiniteTransition(label = "writingEnergy")
      val value by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec =
            infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
          label = "energySweep",
        )
      value
    } else {
      0.25f
    }

  drawWithContent {
    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    // Calm "1 + 1 = 3" overlapping translucent washes using domain seed neighbours.
    drawRoundRect(
      brush =
        Brush.radialGradient(
          colors =
            listOf(warmNeighbor.copy(alpha = if (isReasoning) 0.16f else 0.09f), Color.Transparent),
          center = Offset(size.width * 0.16f, size.height * 0.08f),
          radius = size.maxDimension * 0.68f,
        ),
      cornerRadius = cr,
    )
    drawRoundRect(
      brush =
        Brush.radialGradient(
          colors =
            listOf(deepNeighbor.copy(alpha = if (isReasoning) 0.14f else 0.07f), Color.Transparent),
          center = Offset(size.width * 0.86f, size.height * 0.92f),
          radius = size.maxDimension * 0.62f,
        ),
      cornerRadius = cr,
    )
    drawContent()
    // Luminous sweep rim while reasoning; calm hairline rim at rest.
    val angle = phase * 2f * PI.toFloat()
    val start =
      Offset(size.width * (0.5f + 0.5f * cos(angle)), size.height * (0.5f + 0.5f * sin(angle)))
    val end = Offset(size.width - start.x, size.height - start.y)
    drawRoundRect(
      brush =
        Brush.linearGradient(
          colors =
            if (isReasoning) {
              listOf(
                warmNeighbor.copy(alpha = 0.85f),
                primary.copy(alpha = 0.45f),
                deepNeighbor.copy(alpha = 0.80f),
              )
            } else {
              listOf(
                warmNeighbor.copy(alpha = 0.28f),
                Color.Transparent,
                deepNeighbor.copy(alpha = 0.22f),
              )
            },
          start = start,
          end = end,
        ),
      cornerRadius = cr,
      style = Stroke(width = (if (isReasoning) 2.2.dp else 1.dp).toPx()),
    )
  }
}

/** Target-anchored luminous state pill replacing a generic spinner during active reasoning. */
@Composable
internal fun ReasoningStatePill(
  label: String,
  animationsEnabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary
  val warm = primary.shiftHueLuminance(hueDeltaDegrees = 16f, lightnessDelta = 0.10f)
  val pulse =
    if (animationsEnabled) {
      val transition = rememberInfiniteTransition(label = "reasoningDot")
      val v by
        transition.animateFloat(
          initialValue = 0.45f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
          label = "dotPulse",
        )
      v
    } else {
      0.85f
    }

  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
      Box(
        Modifier.size(8.dp)
          .background(
            brush =
              Brush.radialGradient(
                listOf(warm.copy(alpha = pulse), primary.copy(alpha = pulse * 0.7f))
              ),
            shape = CircleShape,
          )
      )
      Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun AmbientWritingCanvasPreview() {
  MaterialTheme {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier =
        Modifier.padding(16.dp)
          .luminousWritingCanvas(isReasoning = true, animationsEnabled = false),
    ) {
      Box(Modifier.padding(20.dp)) {
        ReasoningStatePill(label = "Reasoning…", animationsEnabled = false)
      }
    }
  }
}
