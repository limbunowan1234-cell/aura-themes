package com.darjeelingwebstudio.aura.themes.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.darjeelingwebstudio.aura.themes.R

/**
 * Brand type, both SIL Open Font License (licences in assets/licenses):
 * Sora for clocks and big display text, Inter for everything else.
 */
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weights: IntRange): FontFamily = FontFamily(
    weights.step(100).map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

val Sora: FontFamily = variable(R.font.sora, 100..800)
val Inter: FontFamily = variable(R.font.inter, 100..900)

/** Material type scale with Inter everywhere, Sora for display/headline sizes. */
val AuraTypography: Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = Sora), displayMedium = displayMedium.copy(fontFamily = Sora),
        displaySmall = displaySmall.copy(fontFamily = Sora), headlineLarge = headlineLarge.copy(fontFamily = Sora),
        headlineMedium = headlineMedium.copy(fontFamily = Sora), headlineSmall = headlineSmall.copy(fontFamily = Sora),
        titleLarge = titleLarge.copy(fontFamily = Inter), titleMedium = titleMedium.copy(fontFamily = Inter),
        titleSmall = titleSmall.copy(fontFamily = Inter), bodyLarge = bodyLarge.copy(fontFamily = Inter),
        bodyMedium = bodyMedium.copy(fontFamily = Inter), bodySmall = bodySmall.copy(fontFamily = Inter),
        labelLarge = labelLarge.copy(fontFamily = Inter), labelMedium = labelMedium.copy(fontFamily = Inter),
        labelSmall = labelSmall.copy(fontFamily = Inter),
    )
}
