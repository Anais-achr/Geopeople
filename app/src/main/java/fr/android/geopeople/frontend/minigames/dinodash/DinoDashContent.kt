package fr.android.geopeople.frontend.minigames.dinodash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DinoDashContent(
    gameState: GameState,
    timeLeft: Int,
    steps: Int,
    targetSteps: Int,
    permissionDenied: Boolean,
    onStartClicked: () -> Unit,
) {
    val backgroundColor = when (gameState) {
        GameState.LOSE -> Color(0xFFB71C1C)
        GameState.WIN -> Color(0xFF1B5E20)
        else -> Color(0xFF121212)
    }

    // Avance du T-Rex vers toi: 0 au début, 1 à la fin
    val chaseProgress = ((10 - timeLeft).coerceAtLeast(0)) / 10f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // T-Rex en fond d'écran, prend tout l'espace
        ChasingTRexFront(
            isChasing = gameState == GameState.RUNNING,
            chaseProgress = chaseProgress,
            modifier = Modifier.fillMaxSize()
        )

        // UI par-dessus le T-Rex
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Bloc du haut: titre + infos
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "DinoDash",
                    color = Color.White,
                    fontSize = 32.sp
                )
                Text(
                    text = "Objectif: $targetSteps pas en 10s",
                    color = Color.White,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = "Temps restant: $timeLeft",
                    color = Color.White,
                    fontSize = 24.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = "Pas: $steps",
                    color = Color.White,
                    fontSize = 28.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )

                if (permissionDenied) {
                    Text(
                        text = "Permission refusée ou capteur indisponible.",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Bloc du bas: boutons / messages
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (gameState) {
                    GameState.IDLE -> {
                        Button(onClick = onStartClicked) {
                            Text("Démarrer")
                        }
                    }

                    GameState.RUNNING -> {
                        Text(
                            text = "Cours !",
                            color = Color.White,
                            fontSize = 22.sp
                        )
                    }

                    GameState.WIN -> {
                        Text(
                            text = "Bravo !",
                            color = Color.White,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Récupération de la carte…",
                            color = Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }

                    GameState.LOSE -> {
                        Text(
                            text = "Perdu !",
                            color = Color.White,
                            fontSize = 22.sp
                        )
                    }
                }
            }
        }
    }
}
