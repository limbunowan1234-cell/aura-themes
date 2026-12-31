package com.darjeelingwebstudio.aura.themes.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Aura {
    val Black = Color(0xFF050506)
    val Surface = Color(0xFF111113)
    val Raised = Color(0xFF1A1A1D)
    val Line = Color(0x22F2EFE9)
    val Ink = Color(0xFFF2EFE9)
    val Dim = Color(0x99F2EFE9)
    val Faint = Color(0x55F2EFE9)
    val Good = Color(0xFF9BD8A4)
    val Warn = Color(0xFFF0C674)
}

@Composable
fun AuraAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Aura.Ink,
            onPrimary = Aura.Black,
            secondary = Aura.Dim,
            background = Aura.Black,
            onBackground = Aura.Ink,
            surface = Aura.Surface,
            onSurface = Aura.Ink,
            surfaceVariant = Aura.Raised,
            onSurfaceVariant = Aura.Dim,
            outline = Aura.Line,
            secondaryContainer = Aura.Raised,
            onSecondaryContainer = Aura.Ink,
        ),
        typography = AuraTypography,
        content = content,
    )
}

@Composable
fun AuraGlyph(@DrawableRes res: Int, size: Dp = 22.dp, tint: Color = Aura.Ink, modifier: Modifier = Modifier) {
    Icon(painterResource(res), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = Aura.Dim,
        fontSize = 11.sp,
        letterSpacing = 1.6.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier,
    )
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)) {
        Text(title, color = Aura.Ink, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) Text(subtitle, color = Aura.Dim, fontSize = 14.sp)
    }
}

@Composable
fun AuraCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Aura.Surface)
            .border(1.dp, Aura.Line, RoundedCornerShape(20.dp)),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}
