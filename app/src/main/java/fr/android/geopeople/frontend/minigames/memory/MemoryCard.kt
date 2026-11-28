package fr.android.geopeople.frontend.minigames.memory

import kotlin.collections.flatMap
import kotlin.collections.shuffled

data class MemoryCard(
    val fish: Fish,
    val sample: Int, //0 or 1 for the pair
) {
    init {
        require(sample == 0 || sample == 1) { "sample must be 0 or 1" }
    }
    companion object {
        fun fromPairs(fishes: List<Fish>, pairCount: Int): List<MemoryCard> {
            require(pairCount >= 0) { "pairCount must be >= 0" }
            if (pairCount == 0) return emptyList()
            val picked = fishes.pickRandomElements(pairCount)
            return picked.flatMap { fish -> listOf(MemoryCard(fish, 0), MemoryCard(fish, 1)) }.shuffled()
        }
    }
}

