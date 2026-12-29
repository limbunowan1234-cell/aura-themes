package com.darjeelingwebstudio.aura.themes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.R

/**
 * Shown behind Android's "Set as default home app" dialog, which opens by itself.
 * The button only matters if the user closed that dialog without choosing.
 */
@Composable
fun ActivationScreen(onMakeDefault: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Aura.Black).navigationBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AuraGlyph(R.drawable.nav_setup, size = 44.dp)
        Spacer(Modifier.height(18.dp))
        Text("Launcher AD", color = Aura.Ink, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose Launcher AD and tap Set as default.\nWallpapers, icons and widgets are set up for you.",
            color = Aura.Dim, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onMakeDefault,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
        ) { Text("Start Launcher AD") }
    }
}
