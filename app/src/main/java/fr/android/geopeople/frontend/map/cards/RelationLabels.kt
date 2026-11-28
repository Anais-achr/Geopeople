package fr.android.geopeople.frontend.map.cards

object RelationLabels {
    private val metaValues = setOf("direct", "capture")

    /** Propriétés Wikidata (P{id}) stockées en base sous rel_{id}. */
    private val wikidataPropertyType = mapOf(
        19 to "naissance",
        20 to "deces",
        69 to "scolarite",
        119 to "sepulture",
        551 to "residence",
        937 to "travail",
    )

    private val wikidataPropertyLabel = mapOf(
        463 to "Membre de",
        54 to "Membre de",
        102 to "Membre de",
    )

    /** type_lien SQL : naissance, deces, residence, travail, sepulture, scolarite, autre, rel_* */
    fun canonicalType(typeLien: String?): String {
        if (typeLien.isNullOrBlank() || typeLien.lowercase().trim() in metaValues) {
            return "autre"
        }
        val raw = typeLien.lowercase().trim()
        if (raw.startsWith("rel_")) {
            val propertyId = raw.removePrefix("rel_").toIntOrNull()
            if (propertyId != null) {
                wikidataPropertyType[propertyId]?.let { return it }
            }
            return raw
        }
        return raw
    }

    fun format(typeLien: String?): String {
        if (typeLien.isNullOrBlank() || typeLien.lowercase().trim() in metaValues) {
            return "Autre"
        }
        val raw = typeLien.lowercase().trim()
        if (raw.startsWith("rel_")) {
            val propertyId = raw.removePrefix("rel_").toIntOrNull()
            if (propertyId != null) {
                wikidataPropertyLabel[propertyId]?.let { return it }
            }
        }
        return when (canonicalType(typeLien)) {
            "naissance" -> "Naissance"
            "deces" -> "Décès"
            "residence" -> "Résidence"
            "travail" -> "Travail"
            "sepulture" -> "Sépulture"
            "scolarite" -> "Scolarité"
            "autre" -> "Autre"
            else -> if (raw.startsWith("rel_")) "Lié à ce lieu" else typeLien.replaceFirstChar { it.uppercase() }
        }
    }

    fun isDisplayableRelation(value: String): Boolean =
        value.isNotBlank() && value.lowercase().trim() !in metaValues

    fun pickRelation(local: String, server: String): String = when {
        isDisplayableRelation(local) -> format(local)
        isDisplayableRelation(server) -> format(server)
        else -> format(null)
    }

    fun pickLieu(local: String, server: String): String =
        local.takeIf { it.isNotBlank() } ?: server.takeIf { it.isNotBlank() } ?: "—"
}
