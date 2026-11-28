package fr.android.geopeople.frontend.minigames.memory

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.ranges.coerceIn

@Composable
fun GoldroidLoadScreen(duration: Long = 5000L, onLoaded: () -> Unit, modifier: Modifier = Modifier){
    var fillRatio by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(duration) {
        fillRatio = 0f
        val startTime = SystemClock.elapsedRealtime()
        while (fillRatio < 1.0f) {
            delay(20L)
            val pastTime = SystemClock.elapsedRealtime() - startTime
            fillRatio = (pastTime.toFloat() / duration).coerceIn(0f, 1f)
        }
        onLoaded()
    }

    Column(modifier = modifier.fillMaxSize()) {
        GoldroidDisplayer(
            message = "Chargement...",
            modifier = Modifier
                .weight(0.9f)
                .fillMaxWidth()
                .padding(12.dp)
        )
        LoadBar(
            backgroundColor = Color.White,
            foregroundColor = Color(0xFF1E88E5),
            fillRatio = fillRatio,
            modifier = Modifier
                .weight(0.1f)
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}