package fr.android.geopeople.frontend.map.cards

data class PersonalityInfo(
    val id: Int,
    val name: String,
    val description: String,
    val prenom: String? = null,
    val nom: String? = null,
)
