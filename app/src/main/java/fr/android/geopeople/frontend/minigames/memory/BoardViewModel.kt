package fr.android.geopeople.frontend.minigames.memory

import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlin.collections.indices
import kotlin.collections.isNotEmpty
import kotlin.collections.plus
import kotlin.collections.toList

class BoardViewModel : ViewModel() {
    var cards by mutableStateOf<List<MemoryCard>>(emptyList())
        private set

    var foundFishes by mutableStateOf<Set<Fish>>(emptySet())
        private set

    var flippedIndices by mutableStateOf<Set<Int>>(emptySet())
        private set

    var attempts by mutableIntStateOf(0)
        private set

    var startedAtMs by mutableLongStateOf(0L)
        private set

    var finishedAtMs by mutableLongStateOf(0L)
        private set

    val pairsFound: Int get() = foundFishes.size
    val totalPairs: Int get() = cards.size / 2
    val isFinished: Boolean get() = cards.isNotEmpty() && pairsFound == totalPairs

    fun startNewGame(newCards: List<MemoryCard>) {
        cards = newCards
        foundFishes = emptySet()
        flippedIndices = emptySet()
        attempts = 0
        startedAtMs = 0L
        finishedAtMs = 0L
    }

    fun onCardClick(index: Int) {
        Log.d("Memory", "clic sur carte $index — flipped=$flippedIndices")
        if (index !in cards.indices) return
        if (isFinished){ Log.d("Memory", "STOP: jeu terminé");return}

        val card = cards[index]
        if (card.fish in foundFishes){ Log.d("Memory", "STOP: poisson déjà trouvé"); return }
        if (index in flippedIndices) { Log.d("Memory", "STOP: carte déjà retournée"); return }
        if (flippedIndices.size >= 2) { Log.d("Memory", "STOP: déjà 2 cartes"); return }

        if (startedAtMs == 0L) {
            startedAtMs = SystemClock.elapsedRealtime()
        }

        flippedIndices = flippedIndices + index
    }

    fun onAttemptResolved(match: Boolean) {
        attempts += 1
        if (match) {
            val idx = flippedIndices.toList()
            if (idx.size == 2) {
                val fish = cards[idx[0]].fish
                foundFishes = foundFishes + fish
            }
            flippedIndices = emptySet()
            if (isFinished && finishedAtMs == 0L) {
                finishedAtMs = SystemClock.elapsedRealtime()
            }
        }
    }

    fun hideFlipped() {
        flippedIndices = emptySet()
    }
}

