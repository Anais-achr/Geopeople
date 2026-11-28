package fr.android.geopeople.frontend.minigames.memory

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

@Composable
fun MemoryBoardManager(
    cards: List<MemoryCard>,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
    viewModel: BoardViewModel = viewModel(),
    onGameFinished: (elapsedMs: Long) -> Unit = {},
) {
    val visibility by remember(cards, viewModel.foundFishes, viewModel.flippedIndices) {
        derivedStateOf {
            BooleanArray(cards.size) { i ->
                val fishFound = cards[i].fish in viewModel.foundFishes
                fishFound || (i in viewModel.flippedIndices)
            }
        }
    }

    val currentFlipped = viewModel.flippedIndices.sorted()
    Log.d("Memory", "recomposition — flipped=$currentFlipped")
    Log.d("Memory", "visibility=${visibility.toList()}")

    LaunchedEffect(currentFlipped) {
        if (currentFlipped.size != 2) return@LaunchedEffect
        Log.d("Memory", "2 cartes retournées, attente 500ms")
        delay(500L)
        val match = cards[currentFlipped[0]].fish == cards[currentFlipped[1]].fish
        Log.d("Memory", "match=$match")
        viewModel.onAttemptResolved(match = match)
        if (!match) {
            delay(2_000L)
            viewModel.hideFlipped()
        }
    }

    LaunchedEffect(viewModel.isFinished) {
        if (viewModel.isFinished) {
            val elapsed = (viewModel.finishedAtMs - viewModel.startedAtMs).coerceAtLeast(0L)
            onGameFinished(elapsed)
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Paires trouvées: ${viewModel.pairsFound}/${cards.size / 2} — Tentatives: ${viewModel.attempts}",
            style = MaterialTheme.typography.titleMedium,
        )
        Chronometer(startedAtMs = viewModel.startedAtMs)
        MemoryBoardDisplayer(
            cards = cards,
            visibility = visibility,
            aspectRatio = aspectRatio,
            onCardClick = viewModel::onCardClick,
            modifier = Modifier.fillMaxSize(),
        )
    }
}