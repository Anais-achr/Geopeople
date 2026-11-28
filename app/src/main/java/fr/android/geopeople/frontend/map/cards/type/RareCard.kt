package fr.android.geopeople.frontend.map.cards.type

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.android.geopeople.R
import fr.android.geopeople.frontend.map.assets.AdvancedStyle
import fr.android.geopeople.frontend.map.cards.CardLayout
import fr.android.geopeople.frontend.map.cards.PersonalityCard
import fr.android.geopeople.frontend.map.cards.PersonalityInfo
import fr.android.geopeople.frontend.map.cards.cardPart.CardDescriptionInfo
import fr.android.geopeople.frontend.map.cards.cardPart.CardNameInfo
import fr.android.geopeople.frontend.map.cards.cardPart.Splitter

@Composable
fun RareCard(
    card: PersonalityCard,
    @DrawableRes imageId: Int,
    modifier: Modifier = Modifier,
    ratio: Float = 10f / 16f,
    radius: Dp = 24.dp
) {
    val mainColor = Color(0f, 0f, 255f, 0.5f)
    val secondColor = Color(0f, 0f, 255f, 1f)
    val textColor = Color.Black
    val padding = 8.dp

    val cardNameInfo = CardNameInfo(
        text = card.personalityInfo.name,
        modifier = Modifier
            .fillMaxWidth(0.5f)
            .clip(RoundedCornerShape(radius - padding))
            .background(mainColor)
            .border(2.dp, secondColor, RoundedCornerShape(radius - padding))
            .padding(8.dp),
        advancedStyle = AdvancedStyle(
            style = TextStyle(
                color = textColor,
                fontSize = 24.sp
            )
        )
    )

    val cardDescriptionInfo = CardDescriptionInfo(
        relationName = card.relation,
        relationValue = card.lieu,
        power = card.power,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        splitter = Splitter(
            globalStyle = AdvancedStyle(
                style = TextStyle(
                    color = textColor,
                    fontSize = 16.sp
                )
            ),
            relationModifier = {
                Modifier
                    .weight(0.7f)
                    .clip(RoundedCornerShape(radius - padding))
                    .background(mainColor)
                    .border(BorderStroke(2.dp, secondColor), RoundedCornerShape(radius - padding))
                    .padding(8.dp, 4.dp)
            },
            powerModifier = {
                Modifier
                    .weight(0.3f)
                    .clip(RoundedCornerShape(radius - padding))
                    .background(mainColor)
                    .border(BorderStroke(2.dp, secondColor), RoundedCornerShape(radius - padding))
                    .padding(8.dp, 4.dp)
            }
        )
    )

    CardLayout(
        cardNameInfo = cardNameInfo,
        cardDescriptionInfo = cardDescriptionInfo,
        modifier = modifier,
        radius = radius,
        aspectRatio = ratio,
        imageId = imageId,
        personName = card.personalityInfo.name,
        borderStroke = BorderStroke(8.dp, mainColor),
        padding = padding,
    )
}

@Preview(showBackground = true)
@Composable
fun RareCardPreview() {
    val cardInfo = PersonalityCard(
        id = 1,
        personalityInfo = PersonalityInfo(
            id = 1,
            name = "Jack Bauer",
            description = "Un agent déterminé avec des compétences exceptionnelles."
        ),
        intrinsicPower = 20.0,
        relation = "Ami",
        latitude = 48.8566,
        longitude = 2.3522,
        lieu = "Gary"
    )
    RareCard(cardInfo, R.drawable.ic_launcher_background)
}
