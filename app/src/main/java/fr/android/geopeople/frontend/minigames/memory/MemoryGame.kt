package fr.android.geopeople.frontend.minigames.memory

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlin.ranges.coerceAtLeast
import kotlin.ranges.coerceAtMost

private enum class MemoryStage { Loading, Settings, Playing, End }

@Composable
fun MemoryGame(
    modifier: Modifier = Modifier,
    onVictory: () -> Unit = {},
) {
    val context = LocalContext.current
    val fishes = remember { Fish.loadFishes(context) }
    Log.d("MemoryGame", "Poissons chargés : ${fishes.size}")
    val maxPairs = (fishes.size / 2).coerceAtLeast(2).coerceAtMost(32)

    val boardViewModel: BoardViewModel = viewModel()

    var stage by remember { mutableStateOf(MemoryStage.Loading) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    when (stage) {
        MemoryStage.Loading -> {
            GoldroidLoadScreen(
                duration = 1500L,
                onLoaded = { stage = MemoryStage.Settings },
                modifier = modifier,
            )
        }

        MemoryStage.Settings -> {
            MemorySettingsScreen(
                maxPairs = maxPairs,
                modifier = modifier,
                onStart = { pairCount ->
                    val cards = MemoryCard.fromPairs(fishes, pairCount)
                    boardViewModel.startNewGame(cards)
                    stage = MemoryStage.Playing
                },
            )
        }

        MemoryStage.Playing -> {
            MemoryBoardManager(
                cards = boardViewModel.cards,
                aspectRatio = 1f,
                modifier = modifier,
                viewModel = boardViewModel,
                onGameFinished = { ms ->
                    elapsedMs = ms
                    stage = MemoryStage.End
                },
            )

            LaunchedEffect(boardViewModel.cards) {
                //return to settings au cas où
                if (boardViewModel.cards.isEmpty()) stage = MemoryStage.Settings
            }
        }

        MemoryStage.End -> {
            LaunchedEffect(Unit) {
                delay(1_500)
                onVictory()
            }
            MemoryEndScreen(
                pairsFound = boardViewModel.pairsFound,
                elapsedMs = elapsedMs,
                modifier = modifier,
                onRestart = { /* capture : retour auto après victoire */ },
            )
        }
    }
}

