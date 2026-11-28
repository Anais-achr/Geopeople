package fr.android.geopeople.frontend.map.cards.cardPart

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import fr.android.geopeople.frontend.map.assets.AdvancedStyle
import fr.android.geopeople.frontend.map.assets.AdvancedText

data class CardNameInfo(
    val text: String,
    val modifier: Modifier = Modifier,
    val advancedStyle: AdvancedStyle = AdvancedStyle()
)

@Composable
fun CardName(info: CardNameInfo) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = info.modifier
    ) {
        AdvancedText(
            text = info.text,
            advancedStyle = info.advancedStyle,
            autoResize = true
        )
    }
}