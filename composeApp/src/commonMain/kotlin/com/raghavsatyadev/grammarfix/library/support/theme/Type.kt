@file:OptIn(ExperimentalTextApi::class)

package com.raghavsatyadev.grammarfix.library.support.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.gflex_variable
import org.jetbrains.compose.resources.Font

private const val TABULAR = "tnum"

@Composable
private fun googleSansFlexFamily(
  opsz: Float,
  rond: Float,
  wdth: Float,
  grade: Int,
): FontFamily =
  FontFamily(
    listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
      )
      .map { weight ->
        Font(
          resource = Res.font.gflex_variable,
          weight = weight,
          style = FontStyle.Normal,
          variationSettings =
            FontVariation.Settings(
              FontVariation.weight(weight.weight),
              FontVariation.width(wdth),
              FontVariation.grade(grade),
              FontVariation.Setting("opsz", opsz),
              FontVariation.Setting("ROND", rond),
            ),
        )
      }
  )

@Composable
fun getAppFontFamily(darkTheme: Boolean = true): FontFamily =
  googleSansFlexFamily(
    opsz = 16f,
    rond = 15f,
    wdth = 100f,
    grade = if (darkTheme) -25 else 0,
  )

@Composable
fun getAppTypoGraphy(darkTheme: Boolean = true): Typography {
  val bodyGrade = if (darkTheme) -25 else 0
  val displayFamily =
    googleSansFlexFamily(opsz = 96f, rond = 65f, wdth = 104f, grade = bodyGrade)
  val headlineFamily =
    googleSansFlexFamily(opsz = 48f, rond = 65f, wdth = 104f, grade = bodyGrade)
  val bodyFamily =
    googleSansFlexFamily(opsz = 16f, rond = 15f, wdth = 100f, grade = bodyGrade)

  val baseline = Typography()

  return Typography(
    displayLarge =
      baseline.displayLarge.copy(
        fontFamily = displayFamily,
        fontSize = 36.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = (36 * 1.1).sp,
        letterSpacing = (-0.03).em,
        fontFeatureSettings = TABULAR,
      ),
    displayMedium =
      baseline.displayMedium.copy(
        fontFamily = displayFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = (30 * 1.15).sp,
        letterSpacing = (-0.025).em,
        fontFeatureSettings = TABULAR,
      ),
    displaySmall =
      baseline.displaySmall.copy(
        fontFamily = displayFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = (24 * 1.2).sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = TABULAR,
      ),
    headlineLarge =
      baseline.headlineLarge.copy(
        fontFamily = headlineFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = (24 * 1.2).sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = TABULAR,
      ),
    headlineMedium =
      baseline.headlineMedium.copy(
        fontFamily = headlineFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = (20 * 1.25).sp,
        letterSpacing = (-0.015).em,
        fontFeatureSettings = TABULAR,
      ),
    headlineSmall =
      baseline.headlineSmall.copy(
        fontFamily = headlineFamily,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = (17 * 1.3).sp,
        fontFeatureSettings = TABULAR,
      ),
    titleLarge =
      baseline.titleLarge.copy(
        fontFamily = headlineFamily,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
        fontFeatureSettings = TABULAR,
      ),
    titleMedium =
      baseline.titleMedium.copy(
        fontFamily = bodyFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 19.sp,
      ),
    titleSmall =
      baseline.titleSmall.copy(
        fontFamily = bodyFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 17.sp,
        fontFeatureSettings = TABULAR,
      ),
    bodyLarge =
      baseline.bodyLarge.copy(
        fontFamily = bodyFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = (15 * 1.45).sp,
      ),
    bodyMedium =
      baseline.bodyMedium.copy(
        fontFamily = bodyFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = (13 * 1.4).sp,
      ),
    bodySmall =
      baseline.bodySmall.copy(
        fontFamily = bodyFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = (11 * 1.3).sp,
      ),
    labelLarge =
      baseline.labelLarge.copy(
        fontFamily = bodyFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 14.sp,
        letterSpacing = 0.02.em,
        fontFeatureSettings = TABULAR,
      ),
    labelMedium =
      baseline.labelMedium.copy(
        fontFamily = bodyFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 13.sp,
      ),
    labelSmall =
      baseline.labelSmall.copy(
        fontFamily = bodyFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 12.sp,
        fontFeatureSettings = TABULAR,
      ),
  )
}
