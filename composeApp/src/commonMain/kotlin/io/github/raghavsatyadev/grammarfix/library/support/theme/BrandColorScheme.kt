// Google AI-Era Borealis Cobalt palette for GrammarFix, with Violet tone & Emerald ready accents.
// Pure OLED #000000 dark canvas and pure #FFFFFF light canvas with quiet smoked/frost glass.

package io.github.raghavsatyadev.grammarfix.library.support.theme

import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme

internal val GrammarFixHue = EnergyHue.Cobalt

internal val BrandLightScheme =
  energyLightColorScheme(
    hue = GrammarFixHue,
    secondary = EnergyHue.Violet,
    tertiary = EnergyHue.Emerald,
  )

internal val BrandDarkScheme =
  energyDarkColorScheme(
    hue = GrammarFixHue,
    secondary = EnergyHue.Violet,
    tertiary = EnergyHue.Emerald,
  )
