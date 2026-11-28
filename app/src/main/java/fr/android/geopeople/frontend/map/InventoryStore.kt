package fr.android.geopeople.frontend.map

import fr.android.geopeople.backend.data.CarteApi
import fr.android.geopeople.backend.data.Test
import fr.android.geopeople.frontend.map.cards.PersonalityCard
import fr.android.geopeople.frontend.map.cards.PersonalityInfo
import fr.android.geopeople.frontend.map.cards.RelationLabels
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object InventoryStore {
    private val _cards = MutableStateFlow<List<PersonalityCard>>(emptyList())
    val cards: StateFlow<List<PersonalityCard>> = _cards.asStateFlow()

    fun add(card: PersonalityCard) {
        _cards.update { current ->
            if (current.any { it.personalityInfo.id == card.personalityInfo.id }) current
            else current + card.withDisplayFields()
        }
    }

    fun removeByCarteId(carteId: Int) {
        _cards.update { current -> current.filter { it.id != carteId } }
    }

    suspend fun loadMergedFromServer(): List<PersonalityCard> {
        val serverCards = CarteApi.fetchInventaire().map { it.toPersonalityCard() }
        return publishMerge(serverCards)
    }

    /** Fusionne l'inventaire local et celui du serveur (une carte par personnalité). */
    fun mergeWith(serverCards: List<PersonalityCard>): List<PersonalityCard> {
        val byPersonality = serverCards.associateBy { it.personalityInfo.id }.toMutableMap()
        _cards.value.forEach { local ->
            val server = byPersonality[local.personalityInfo.id]
            byPersonality[local.personalityInfo.id] = when (server) {
                null -> local.withDisplayFields()
                else -> server.withDisplayFields().copy(
                    relation = RelationLabels.pickRelation(local.relation, server.relation),
                    lieu = RelationLabels.pickLieu(local.lieu, server.lieu),
                )
            }
        }
        return byPersonality.values.map { it.withDisplayFields() }
    }

    private fun publishMerge(serverCards: List<PersonalityCard>): List<PersonalityCard> {
        val merged = mergeWith(serverCards)
        _cards.value = merged
        return merged
    }
}

private fun PersonalityCard.withDisplayFields(): PersonalityCard = copy(
    relation = RelationLabels.format(relation),
    lieu = lieu.ifBlank { "—" },
)

fun Test.ApiInventaireCarte.toPersonalityCard(): PersonalityCard = PersonalityCard(
    id = id.toInt(),
    personalityInfo = PersonalityInfo(
        id = idPersonnage.toInt(),
        name = nomPersonnage,
        description = "",
        prenom = prenom,
        nom = nom,
    ),
    intrinsicPower = puissance,
    relation = RelationLabels.format(nomRelation),
    latitude = latitude,
    longitude = longitude,
    lieu = nomLieu.orEmpty(),
    prenom = prenom,
    nom = nom,
    dateNaissance = dateNaissance,
    dateDeces = dateDeces,
)

/** Convertit une carte de la map (capturee) vers le modele d'inventaire. */
fun Test.CardPlacement.toPersonalityCard(): PersonalityCard {
    val parts = personName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val prenom = parts.firstOrNull()
    val nom = parts.drop(1).joinToString(" ").ifBlank { null }
    return PersonalityCard(
        id = carteId.toInt(),
        personalityInfo = PersonalityInfo(
            id = idPersonnage.toInt(),
            name = personName,
            description = "",
            prenom = prenom,
            nom = nom,
        ),
        intrinsicPower = puissance,
        relation = RelationLabels.format(relationName),
        latitude = latitude,
        longitude = longitude,
        lieu = lieu.orEmpty(),
        prenom = prenom,
        nom = nom,
    )
}
