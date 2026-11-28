package fr.android.geopeople.frontend.map.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.android.geopeople.R
import fr.android.geopeople.frontend.map.cards.type.AtypicalCard
import fr.android.geopeople.frontend.map.cards.type.CommonCard
import fr.android.geopeople.frontend.map.cards.type.ImpossibleCard
import fr.android.geopeople.frontend.map.cards.type.RareCard

enum class TypeCard(val limitPower: Int) {
    COMMON(20),
    ATYPICAL(30),
    RARE(60),
    IMPOSSIBLE(100)
}

data class PersonalityCard(
    val id: Int,
    val personalityInfo: PersonalityInfo,
    val intrinsicPower: Double,
    val relation: String,
    val latitude: Double,
    val longitude: Double,
    val lieu: String,
    val prenom: String? = personalityInfo.prenom,
    val nom: String? = personalityInfo.nom,
    val dateNaissance: String? = null,
    val dateDeces: String? = null,
) {
    val power: Int = (intrinsicPower * 10).toInt().coerceAtLeast(1)
    val collections: List<Collection> by lazy { Collections of this }

    val typeCard = when (power) {
        in 0..TypeCard.COMMON.limitPower -> TypeCard.COMMON
        in 0..TypeCard.ATYPICAL.limitPower -> TypeCard.ATYPICAL
        in 0..TypeCard.RARE.limitPower -> TypeCard.RARE
        else -> TypeCard.IMPOSSIBLE
    }
    @Composable
    fun Card(ratio: Float = 10 / 16.toFloat(), radius: Dp = 24.dp) {
        return when (typeCard) {
            TypeCard.COMMON -> CommonCard(
                this,
                R.drawable.ic_launcher_background,
                ratio = ratio,
                radius = radius
            )

            TypeCard.ATYPICAL -> AtypicalCard(
                this,
                R.drawable.ic_launcher_background,
                ratio = ratio,
                radius = radius
            )

            TypeCard.RARE -> RareCard(
                this,
                R.drawable.ic_launcher_background,
                ratio = ratio,
                radius = radius
            )

            TypeCard.IMPOSSIBLE -> ImpossibleCard(
                this,
                R.drawable.ic_launcher_background,
                ratio = ratio,
                radius = radius
            )

        }
    }
}


