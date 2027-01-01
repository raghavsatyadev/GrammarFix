@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.library.support.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyMotion
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue

/** Cards 24 dp, hero surfaces and sheets 28 dp, pills small. */
val appShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

/** Google AI-Era Borealis Cobalt root theme (pure #000000 night / #FFFFFF day). */
@Composable
fun AppTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
  val scheme = if (darkTheme) BrandDarkScheme else BrandLightScheme
  CompositionLocalProvider(
    LocalAppEnergyHue provides GrammarFixHue,
    LocalContentColor provides scheme.onBackground,
  ) {
    MaterialExpressiveTheme(
      colorScheme = scheme,
      typography = getAppTypoGraphy(darkTheme = darkTheme),
      shapes = appShapes,
      motionScheme = EnergyMotion,
      content = content,
    )
  }
}
