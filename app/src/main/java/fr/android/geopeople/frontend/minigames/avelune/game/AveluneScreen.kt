package fr.android.geopeople.frontend.minigames.avelune.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.avelune.game.assets.GameCanvas
import com.example.avelune.game.assets.GameStatus
import com.example.avelune.game.assets.LevelLoader
import com.example.avelune.game.assets.PhysicEngine
import fr.android.geopeople.R

@Composable
fun AveluneScreen(
    modifier: Modifier = Modifier,
    onResult: (won: Boolean) -> Unit = {},
    onExit: () -> Unit = {},
) {
    var resultHandled by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (!resultHandled) onExit()
        }
    }

    val context = LocalContext.current

    val levels = remember {
        listOf(
            R.raw.level_1,
            R.raw.level_2,
            R.raw.level_3
        )
    }

    var currentLevelResId by remember { mutableIntStateOf(levels.random()) }
    var gameStatus by remember { mutableStateOf<GameStatus>(GameStatus.PLAYING) }

    LaunchedEffect(gameStatus) {
        if (resultHandled) return@LaunchedEffect
        when (gameStatus) {
            GameStatus.WIN -> {
                resultHandled = true
                onResult(true)
            }
            GameStatus.LOSE -> {
                resultHandled = true
                onResult(false)
            }
            GameStatus.PLAYING -> Unit
        }
    }

    // Capteurs
    val averageLuminosityState = PhysicEngine.averageLuminosityState(sampleCount = 5)
    val currentLuminosityState = PhysicEngine.luminosityState()

    // Calibration : On fixe le seuil à 30% de la luminosité ambiante (plus stable)
    var calibratedThreshold by remember { mutableFloatStateOf(-1f) }

    LaunchedEffect(averageLuminosityState.value) {
        if (calibratedThreshold == -1f && averageLuminosityState.value >= 0f) {
            // Seuil à 30% : Si ambiance = 100 lux, seuil = 30 lux.
            // Ambiance (100) > Seuil (30) -> MODE LIGHT (OK)
            // Main sur capteur (~5 lux) < Seuil (30) -> MODE DARK (OK)
            calibratedThreshold = averageLuminosityState.value * 0.3f
        }
    }

    // Écran de calibration ultra rapide
    if (calibratedThreshold == -1f) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A2E)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color.Cyan)
                Spacer(Modifier.height(16.dp))
                Text("CALIBRATION...", color = Color.White)
            }
        }
        return
    }

    val rawLevel = remember(currentLevelResId) {
        val data = LevelLoader.load(context, currentLevelResId)
        LevelLoader.parse(data)
    }

    // Résolution avec le seuil calibré (on utilise calibratedThreshold comme base)
    val levelInfo = remember(rawLevel, calibratedThreshold) {
        LevelLoader.resolve(rawLevel, calibratedThreshold) {
            currentLuminosityState.value
        }
    }

    Box(Modifier
        .fillMaxSize()
        .then(modifier)) {
        when (gameStatus) {
            GameStatus.PLAYING -> {
                GameCanvas(
                    levelInfo.levelParam,
                    onJump = { },
                    onLevelComplete = { gameStatus = it },
                    onCollisionX = { _, _ -> }
                ) {
                    items(levelInfo.objects)
                }
            }

            GameStatus.WIN, GameStatus.LOSE -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A1A2E)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (gameStatus == GameStatus.WIN) "Victoire !" else "Défaite…",
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun EndScreen(text: String, color: Color, onRestart: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
            modifier = Modifier
                .background(color.copy(alpha = 0.4f))
                .padding(24.dp)
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onRestart) {
            Text("PLAY AGAIN", textAlign = TextAlign.Center)
        }
    }
}
