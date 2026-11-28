package fr.android.geopeople.frontend.map.cards

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import fr.android.geopeople.frontend.card.PersonPortrait
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.android.geopeople.R
import fr.android.geopeople.frontend.map.assets.AdvancedStyle
import fr.android.geopeople.frontend.map.cards.cardPart.CardDescription
import fr.android.geopeople.frontend.map.cards.cardPart.CardDescriptionInfo
import fr.android.geopeople.frontend.map.cards.cardPart.CardName
import fr.android.geopeople.frontend.map.cards.cardPart.CardNameInfo
import fr.android.geopeople.frontend.map.cards.cardPart.Splitter


@Composable
fun CardLayout(
    cardNameInfo: CardNameInfo,
    cardDescriptionInfo: CardDescriptionInfo,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 10f / 16f,
    @DrawableRes imageId: Int = R.drawable.ic_launcher_background,
    personName: String? = null,
    borderStroke: BorderStroke = BorderStroke(Dp.Unspecified, Color.Unspecified),
    radius: Dp = 20.dp,
    padding: Dp = 0.dp,
    drawEffect: DrawScope.() -> Unit = {}
) {
    val commonShape = RoundedCornerShape(radius)
    Box(
        modifier
            .aspectRatio(aspectRatio)
            .clip(commonShape)
            .clipToBounds()


    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                drawEffect()
                drawRoundRect(
                    brush = borderStroke.brush,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = borderStroke.width.toPx() * 2f),
                )
            }
        if (!personName.isNullOrBlank()) {
            PersonPortrait(
                personName = personName,
                contentScale = ContentScale.FillBounds,
                placeholderId = imageId,
                modifier = imageModifier,
            )
        } else {
            Image(
                painter = painterResource(imageId),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = imageModifier,
            )
        }
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(borderStroke.width + padding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.15f)
            ) {
                CardName(info = cardNameInfo)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.15f)
            ) {
                CardDescription(info = cardDescriptionInfo)
            }
        }


    }
}


@Preview
@Composable
fun CardLayoutPreview() {
    val splitter = Splitter(
        globalStyle = AdvancedStyle(),
        relationModifier = {
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .fillMaxSize()
                .weight(0.7f)
                .background(Color.Gray)
                .padding(8.dp)
        },
        powerModifier = {
            Modifier
                .weight(0.3f)
                .fillMaxSize()
                .padding(12.dp)
        }
    )
    CardLayout(
        CardNameInfo("Jean Bauer"),
        CardDescriptionInfo(
            relationName = "Birth at",
            relationValue = "Paris",
            power = 10,
            splitter = splitter
        ),
    )
}

@Preview(showBackground = true)
@Composable
fun CardListPreview() {
    val commonSplitter = Splitter(
        globalStyle = AdvancedStyle(),
        relationModifier = {
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .weight(0.7f)
                .background(Color.Gray.copy(alpha = 0.5f))
                .padding(4.dp)
        },
        powerModifier = {
            Modifier
                .weight(0.3f)
                .padding(4.dp)
        }
    )

    val cards = listOf(
        Pair(
            CardNameInfo("Marie Curie"),
            CardDescriptionInfo("Born in", "Warsaw", 85, splitter = commonSplitter)
        ),
        Pair(
            CardNameInfo("Albert Einstein"),
            CardDescriptionInfo("Born in", "Ulm", 1000, splitter = commonSplitter)
        ),
        Pair(
            CardNameInfo("Victor Hugo"),
            CardDescriptionInfo("Lived in", "Paris", 70, splitter = commonSplitter)
        ),
        Pair(
            CardNameInfo("Douglas Adams"),
            CardDescriptionInfo("Born in", "Cambridge", 42, splitter = commonSplitter)
        )
    )

    LazyRow(
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(cards) { (nameInfo, descInfo) ->
            Box(modifier = Modifier.width(200.dp)) {
                CardLayout(
                    cardNameInfo = nameInfo,
                    cardDescriptionInfo = descInfo,
                    borderStroke = BorderStroke(4.dp, Color.Black),
                    radius = 16.dp,
                    padding = 8.dp
                )
            }
        }
    }
}
