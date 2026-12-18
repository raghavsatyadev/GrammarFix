@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.library.support.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Cards 24 dp, hero surfaces and sheets 28 dp, pills small. */
val appShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

/**
 * The app's theme. Dark unless asked otherwise: the app ships dark only, and [darkTheme] exists so
 * screenshot tests can hold the light scheme to the same standard.
 */
@Composable
fun AppTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
  MaterialExpressiveTheme(
    colorScheme = if (darkTheme) BrandDarkScheme else BrandLightScheme,
    typography = getAppTypoGraphy(darkTheme = darkTheme),
    shapes = appShapes,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
