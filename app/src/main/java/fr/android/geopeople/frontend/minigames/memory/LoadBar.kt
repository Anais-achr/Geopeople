package fr.android.geopeople.frontend.minigames.memory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun LoadBar(backgroundColor: Color, foregroundColor: Color, fillRatio: Float, modifier: Modifier = Modifier){
    Row(modifier = modifier) {
        if (fillRatio > 0f) {
            Box(modifier = Modifier.weight(fillRatio).fillMaxHeight().background(foregroundColor))
        }
        if (fillRatio < 1.0f) {
            Box(
                modifier = Modifier.weight(1.0f - fillRatio).fillMaxHeight()
                    .background(backgroundColor)
            )
        }
    }
}