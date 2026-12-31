package com.darjeelingwebstudio.aura.themes.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Launcher AD's own pull-down panel. Android doesn't let any launcher restyle the system
 * notification shade, so this is drawn by the launcher in your style; the button at the
 * bottom opens the real Android notifications.
 */
@Composable
fun ControlCenter(
    style: HomeStyle,
    now: Long,
    stats: Stats,
    torchOn: Boolean,
    note: String,
    onAction: (String) -> Unit,
    onNote: () -> Unit,
    onClose: () -> Unit,
) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    val toggles = standardToggles(torchOn, onAction)
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xF2050506), Color(0xE6050506), Color(0xB3050506))))
            .pointerInput(Unit) { detectTapGestures { onClose() } }
            .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -25) onClose() } },
    ) {
        Column(
            Modifier.statusBarsPadding().padding(top = 8.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            BigDateCard(style, now)
            Spacer(Modifier.height(10.dp))
            StyledCard(style, height = 262) {
                CardTitle(style, "Controls")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TogglesRow(style, toggles.take(4))
                    TogglesRow(style, toggles.drop(4))
                }
            }
            Spacer(Modifier.height(10.dp))
            SystemCard(style, stats)
            Spacer(Modifier.height(10.dp))
            NoteCard(style, note, onNote)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Android notifications", accent, mono, Modifier.weight(1f)) { onAction("notifications") }
                Pill("Settings", accent, mono, Modifier.width(110.dp)) { onAction("settings") }
            }
            Text(
                "Swipe up or tap outside to close", color = accent.copy(alpha = 0.4f), fontSize = 11.sp, fontFamily = mono,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun Pill(text: String, accent: Color, mono: FontFamily?, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(24.dp)).border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
            .background(accent.copy(alpha = 0.08f)).clickable(onClick = onClick).padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = accent, fontSize = 14.sp, fontFamily = mono) }
}
