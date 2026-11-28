package fr.android.geopeople.frontend.map

import fr.android.geopeople.backend.data.Test

object ProximityRules {
    fun cardKey(card: Test.CardPlacement): String =
        when {
            card.personName == Test.DEBUG_CARD_NAME -> "carte:${Test.DEBUG_CARTE_ID}"
            card.carteId != 0L -> "carte:${card.carteId}"
            else -> "personnage:${card.idPersonnage}:${card.personName}"
        }

    fun isAcquirable(
        card: Test.CardPlacement,
        lockedUntilByKey: Map<String, Long>,
        capturedCardKeys: Set<String>,
        ownedPersonalityIds: Set<Int>,
        nowMs: Long,
    ): Boolean {
        val key = cardKey(card)
        if (key in capturedCardKeys) return false
        if (card.idPersonnage.toInt() in ownedPersonalityIds) return false
        val unlockAt = lockedUntilByKey[key] ?: 0L
        return nowMs >= unlockAt
    }

    fun filterAcquirable(
        cards: List<Test.CardPlacement>,
        lockedUntilByKey: Map<String, Long>,
        capturedCardKeys: Set<String>,
        ownedPersonalityIds: Set<Int>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<Test.CardPlacement> =
        cards.filter { isAcquirable(it, lockedUntilByKey, capturedCardKeys, ownedPersonalityIds, nowMs) }
}
