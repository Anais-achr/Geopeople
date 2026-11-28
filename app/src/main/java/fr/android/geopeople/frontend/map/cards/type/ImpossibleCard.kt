package fr.android.geopeople.frontend.map.cards.type

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.android.geopeople.R
import fr.android.geopeople.frontend.map.assets.AdvancedStyle
import fr.android.geopeople.frontend.map.assets.AdvancedTextOutline
import fr.android.geopeople.frontend.map.cards.CardLayout
import fr.android.geopeople.frontend.map.cards.PersonalityCard
import fr.android.geopeople.frontend.map.cards.PersonalityInfo
import fr.android.geopeople.frontend.map.cards.cardPart.CardDescriptionInfo
import fr.android.geopeople.frontend.map.cards.cardPart.CardNameInfo
import fr.android.geopeople.frontend.map.cards.cardPart.Splitter

@Composable
fun ImpossibleCard(
    card: PersonalityCard,
    @DrawableRes imageId: Int,
    modifier: Modifier = Modifier,
    ratio: Float = 10f / 16f,
    radius: Dp = 24.dp
) {
    val mainColor = Color(255f.div(255f), 192f.div(255f), 203f.div(255f), 1f)
    val secondColor = Color.Black
    val textColor = Color.White
    val brush = Brush.verticalGradient(
        listOf(Color.Transparent, secondColor)
    )
    val borderBrush = Brush.verticalGradient(
        listOf(mainColor, Color.Transparent)
    )

    val iconPainter = painterResource(id = R.drawable.star)
    val padding = 4.dp

    val cardNameInfo = CardNameInfo(
        text = card.personalityInfo.name,
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.5f)
            .padding(4.dp),
        advancedStyle = AdvancedStyle(
            style = TextStyle(
                color = textColor,
                fontSize = 32.sp,
            ),
            outline = AdvancedTextOutline(mainColor, 2.sp),
            shadow = Shadow(Color.Black, Offset(3f, 3f), 5f)
        )
    )

    val cardDescriptionInfo = CardDescriptionInfo(
        relationName = card.relation,
        relationValue = card.lieu,
        power = card.power,
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        splitter = Splitter(
            relationStyle = AdvancedStyle(
                style = TextStyle(
                    color = textColor,
                    fontSize = 24.sp,
                ),
            ),
            powerStyle = AdvancedStyle(
                style = TextStyle(
                    color = textColor,
                    fontSize = 24.sp,
                ),
                outline = AdvancedTextOutline(mainColor, 2.sp),
                shadow = Shadow(Color.Black, Offset(3f, 3f), 5f)
            ),
            relationModifier = {
                Modifier
                    .weight(0.7f)
                    .clip(RoundedCornerShape(radius - padding))
                    .background(brush)
                    .border(BorderStroke(2.dp, borderBrush), RoundedCornerShape(radius - padding))
                    .padding(8.dp, 4.dp)
            },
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
        borderStroke = BorderStroke(4.dp, mainColor),
        padding = padding,
    ) {
        val tileSize = size.width / 3.dp.toPx()
        val padding = 15.dp.toPx()
        drawRoundRect(
            Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    secondColor
                ),
                radius = size.width
            )
        )
        rotate(-20f) {
            val extra = 10
            val colCount = (size.width / tileSize).toInt() + extra
            val rowCount = (size.height / tileSize).toInt() + extra
            for (col in -extra / 2 until colCount) {
                for (row in -extra / 2 until rowCount) {
                    translate(
                        col * (tileSize + padding),
                        row * (tileSize + padding)
                    ) {
                        with(iconPainter) {
                            draw(
                                size = Size(tileSize, tileSize),
                                alpha = 0.5f,
                                colorFilter = ColorFilter.tint(mainColor)
                            )
                        }
                    }
                }
            }
        }
    }


}

@Preview(showBackground = true)
@Composable
fun ImpossibleCardPreview() {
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
    ImpossibleCard(cardInfo, R.drawable.ic_launcher_background)
}
