package fr.android.geopeople.frontend.map.cards

data class Collection(
    val name: String,
    val rule: (PersonalityCard) -> Boolean,
)

object Collections {
    private val staticCollections: List<Collection> by lazy {
        typeCardCollectionInitializer() + alphabetCollectionInitializer()
    }

    infix fun of(card: PersonalityCard): List<Collection> =
        staticCollections.filter { it.rule(card) }

    fun groupCardsByCollection(cards: List<PersonalityCard>): Map<String, List<PersonalityCard>> {
        val groups = linkedMapOf<String, MutableList<PersonalityCard>>()

        for (card in cards) {
            for (collection in staticCollections) {
                if (collection.rule(card)) {
                    groups.getOrPut(collection.name) { mutableListOf() }.add(card)
                }
            }
        }

        for (card in cards) {
            PersonBio.initials(card.prenom, card.nom, card.personalityInfo.name)?.let { key ->
                groups.getOrPut("Initiales $key") { mutableListOf() }.add(card)
            }
            PersonBio.birthDayLabel(card.dateNaissance)?.let { label ->
                groups.getOrPut("Nés le $label") { mutableListOf() }.add(card)
            }
            PersonBio.birthYear(card.dateNaissance)?.let { year ->
                groups.getOrPut("Nés en $year") { mutableListOf() }.add(card)
            }
            PersonBio.deathDayLabel(card.dateDeces)?.let { label ->
                groups.getOrPut("Décédés le $label") { mutableListOf() }.add(card)
            }
            PersonBio.deathYear(card.dateDeces)?.let { year ->
                groups.getOrPut("Décédés en $year") { mutableListOf() }.add(card)
            }
        }

        return groups.mapValues { (_, list) -> list.distinctBy { it.id } }
            .filter { it.value.isNotEmpty() }
    }

    fun sortedCollectionNames(names: Iterable<String>): List<String> {
        val typeNames = TypeCard.entries.map { typeCollectionName(it) }
        val letterNames = ('A'..'Z').map { "Lettre $it" }
        val bioPrefixes = listOf("Initiales", "Nés le", "Nés en", "Décédés le", "Décédés en")

        return names.sortedWith(
            compareBy(
                { name ->
                    when {
                        name in typeNames -> typeNames.indexOf(name)
                        name in letterNames -> 10 + letterNames.indexOf(name)
                        else -> {
                            val bioIndex = bioPrefixes.indexOfFirst { name.startsWith(it) }
                            if (bioIndex >= 0) 50 + bioIndex else 100
                        }
                    }
                },
                { it },
            ),
        )
    }

    fun typeCollectionName(type: TypeCard): String = when (type) {
        TypeCard.COMMON -> "Collection commune"
        TypeCard.ATYPICAL -> "Collection atypique"
        TypeCard.RARE -> "Collection rare"
        TypeCard.IMPOSSIBLE -> "Collection impossible"
    }

    private fun alphabetCollectionInitializer(): List<Collection> =
        ('A'..'Z').map { letter ->
            Collection("Lettre $letter") { card ->
                card.personalityInfo.name.startsWith(letter, ignoreCase = true)
            }
        }

    private fun typeCardCollectionInitializer(): List<Collection> =
        TypeCard.entries.map { type ->
            Collection(typeCollectionName(type)) { card -> type == card.typeCard }
        }
}
