package fr.android.geopeople.frontend.map

import fr.android.geopeople.backend.data.Test
import org.osmdroid.util.GeoPoint

/** Logique partagée entre [MapViewModel] et [ProximityBackgroundService]. */
object MapCardFetch {
    const val RADIUS_M = 2000
    const val REFETCH_DISTANCE_M = 500.0

    fun shouldRefetch(last: GeoPoint?, location: GeoPoint, hasApiCards: Boolean): Boolean {
        if (last == null || !hasApiCards) return true
        return last.distanceToAsDouble(location) >= REFETCH_DISTANCE_M
    }

    fun mergeAfterFetch(
        apiCartes: List<Test.ApiCarte>,
        previous: List<Test.CardPlacement>,
        debugCards: List<Test.CardPlacement>,
        capturedCardKeys: Set<String>,
    ): List<Test.CardPlacement> {
        val ownedPersonalityIds = InventoryStore.cards.value.map { it.personalityInfo.id }.toSet()
        val apiCarteIds = apiCartes.map { it.id }.toSet()

        val keptCaptured = previous.filter { card ->
            card.personName != Test.DEBUG_CARD_NAME &&
                card.carteId > 0L &&
                card.carteId !in apiCarteIds &&
                (
                    card.idPersonnage.toInt() in ownedPersonalityIds ||
                        ProximityRules.cardKey(card) in capturedCardKeys
                    )
        }

        val fromApi = Test.fromApiCartes(apiCartes)
            .filter { it.idPersonnage.toInt() !in ownedPersonalityIds }

        return fromApi + keptCaptured + debugCards
    }
}
