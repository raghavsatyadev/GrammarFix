package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.perf_latency
import grammarfix.composeapp.generated.resources.perf_ms
import grammarfix.composeapp.generated.resources.perf_speed
import grammarfix.composeapp.generated.resources.perf_title
import grammarfix.composeapp.generated.resources.perf_tok_s
import grammarfix.composeapp.generated.resources.perf_words_in
import grammarfix.composeapp.generated.resources.perf_words_out
import grammarfix.composeapp.generated.resources.ram_title
import grammarfix.composeapp.generated.resources.ram_value
import grammarfix.composeapp.generated.resources.ram_window
import io.github.raghavsatyadev.grammarfix.engine.CorrectionResult
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.components.oneDecimal
import org.jetbrains.compose.resources.stringResource

/**
 * Bento telemetry strip for Playground runs: flat multi-hue stat tiles + standalone RAM sparkline,
 * avoiding nested cards.
 */
@Composable
internal fun PerformanceCard(result: CorrectionResult, ramHistory: List<Float>, ramMb: Float) {
  val scheme = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(Res.string.perf_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      StatusPill(
        text = stringResource(Res.string.perf_ms, result.latencyMs.toString()),
        tone = StatusTone.ACTIVE,
      )
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MetricTile(
        label = stringResource(Res.string.perf_speed),
        value =
          stringResource(Res.string.perf_tok_s, result.tokensPerSecond.toDouble().oneDecimal()),
        container = scheme.primaryContainer,
        onContainer = scheme.onPrimaryContainer,
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = stringResource(Res.string.perf_latency),
        value = stringResource(Res.string.perf_ms, result.latencyMs.toString()),
        container = scheme.tertiaryContainer,
        onContainer = scheme.onTertiaryContainer,
        modifier = Modifier.weight(1f),
      )
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MetricTile(
        label = stringResource(Res.string.perf_words_in),
        value = result.inputWordCount.toString(),
        container = scheme.surfaceContainerLow,
        onContainer = scheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = stringResource(Res.string.perf_words_out),
        value = result.outputWordCount.toString(),
        container = scheme.surfaceContainerLow,
        onContainer = scheme.onSurface,
        modifier = Modifier.weight(1f),
      )
    }

    RamChart(history = ramHistory, currentMb = ramMb)
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  container: Color,
  onContainer: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = container,
    contentColor = onContainer,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = onContainer.copy(alpha = 0.78f),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = onContainer,
      )
    }
  }
}

/** Sparkline of device RAM over the last [history] samples (one per second). */
@Composable
private fun RamChart(history: List<Float>, currentMb: Float) {
  val points = if (history.size < 2) listOf(currentMb, currentMb) else history
  val minRam = points.min() * 0.9f
  val maxRam = maxOf(points.max() * 1.1f, minRam + 10f)
  val line = MaterialTheme.colorScheme.primary
  val dotCenter = MaterialTheme.colorScheme.surfaceContainerLow

  Surface(
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = stringResource(Res.string.ram_title),
          style = MaterialTheme.typography.labelLarge,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = stringResource(Res.string.ram_value, (currentMb / 1024.0).oneDecimal()),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Canvas(Modifier.fillMaxWidth().height(56.dp)) {
        val stepX = size.width / (points.size - 1)
        val range = maxRam - minRam
        fun yOf(value: Float): Float {
          val normalized = 1f - ((value - minRam) / range).coerceIn(0f, 1f)
          return normalized * (size.height - 8.dp.toPx()) + 4.dp.toPx()
        }

        val path = Path()
        points.forEachIndexed { index, value ->
          val x = index * stepX
          val y = yOf(value)
          if (index == 0) {
            path.moveTo(x, y)
          } else {
            val prevX = (index - 1) * stepX
            val midX = (prevX + x) / 2f
            path.cubicTo(midX, yOf(points[index - 1]), midX, y, x, y)
          }
        }
        val fill =
          Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
          }
        drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = 0.28f), Color.Transparent)))
        drawPath(
          path,
          color = line,
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val last = Offset(size.width, yOf(points.last()))
        drawCircle(line, radius = 4.dp.toPx(), center = last)
        drawCircle(dotCenter, radius = 2.dp.toPx(), center = last)
      }
      Text(
        text = stringResource(Res.string.ram_window, points.size.toString()),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
