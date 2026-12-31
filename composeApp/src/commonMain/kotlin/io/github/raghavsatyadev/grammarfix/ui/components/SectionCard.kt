package io.github.raghavsatyadev.grammarfix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy

/** The Borealis smoked/frost glass container every section of GrammarFix sits in. */
@Composable
fun SectionCard(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  trailing: @Composable () -> Unit = {},
  content: @Composable ColumnScope.() -> Unit,
) {
  val appHue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  val iconTint = if (dark) appHue.darkInk else appHue.ink
  GlassPanel(
    shape = MaterialTheme.shapes.extraLarge,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(appHue.core.copy(alpha = if (dark) 0.16f else 0.12f))
              .border(1.dp, iconTint.copy(alpha = 0.35f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        trailing()
      }
      content()
    }
  }
}

/** How a [StatusPill] reads: fine, in progress, needs attention, or neutral. */
enum class StatusTone {
  POSITIVE,
  ACTIVE,
  NEGATIVE,
  NEUTRAL,
}

@Composable
fun StatusPill(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
  val hue =
    when (tone) {
      StatusTone.POSITIVE -> EnergyHue.Emerald
      StatusTone.ACTIVE -> EnergyHue.Cobalt
      StatusTone.NEGATIVE -> EnergyHue.Coral
      StatusTone.NEUTRAL -> null
    }
  EnergyBadge(hue = hue, modifier = modifier) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

/** One decimal place, without platform formatting APIs (not available in common code). */
fun Double.oneDecimal(): String = ((this * 10).toLong() / 10.0).toString()
