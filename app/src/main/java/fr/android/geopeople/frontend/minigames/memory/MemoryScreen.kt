package fr.android.geopeople.frontend.minigames.memory

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun MemoryScreen(
    onResult: (won: Boolean) -> Unit = {},
    onExit: () -> Unit = {},
) {
    var resultHandled by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (!resultHandled) onExit()
        }
    }

    MemoryGame(
        modifier = Modifier.fillMaxSize(),
        onVictory = {
            if (resultHandled) return@MemoryGame
            resultHandled = true
            onResult(true)
        },
    )
}
