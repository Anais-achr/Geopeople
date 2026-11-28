package fr.android.geopeople.frontend.minigames.memory

import kotlin.random.Random

fun <T> List<T>.pickRandomElements(n: Int, random: Random = Random.Default): List<T> {
    require(n >= 0) { "n must be >= 0" }
    if (n == 0) return emptyList()
    if (isEmpty()) return emptyList()
    require(n <= size) { "n ($n) must be <= list size ($size)" }
    return shuffled(random).take(n)
}