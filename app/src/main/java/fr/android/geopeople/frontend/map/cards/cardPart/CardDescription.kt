package fr.android.geopeople.frontend.map.cards.cardPart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import fr.android.geopeople.frontend.map.assets.AdvancedStyle
import fr.android.geopeople.frontend.map.assets.AdvancedText

data class CardDescriptionInfo(
    val relationName: String,
    val relationValue: String,
    val power: Int,
    val modifier: Modifier = Modifier,
    val horizontalArrangement: Arrangement.Horizontal = Arrangement.SpaceBetween,
    val splitter: Splitter = Splitter()
)

data class Splitter(
    val relationNameStyle: AdvancedStyle = AdvancedStyle(),
    val relationValueStyle: AdvancedStyle = AdvancedStyle(),
    val powerNameStyle: AdvancedStyle = AdvancedStyle(),
    val powerValueStyle: AdvancedStyle = AdvancedStyle(),
    val relationModifier: RowScope.() -> Modifier = { Modifier.weight(0.7f) },
    val powerModifier: RowScope.() -> Modifier = { Modifier.weight(0.3f) }
) {
    constructor(
        globalStyle: AdvancedStyle = AdvancedStyle(),
        relationModifier: RowScope.() -> Modifier = { Modifier.weight(0.7f) },
        powerModifier: RowScope.() -> Modifier = { Modifier.weight(0.3f) }
    ) : this(
        relationNameStyle = globalStyle,
        relationValueStyle = globalStyle,
        powerNameStyle = globalStyle,
        powerValueStyle = globalStyle,
        relationModifier = relationModifier,
        powerModifier = powerModifier
    )

    constructor(
        relationStyle: AdvancedStyle,
        powerStyle: AdvancedStyle,
        relationModifier: RowScope.() -> Modifier = { Modifier.weight(0.7f) },
        powerModifier: RowScope.() -> Modifier = { Modifier.weight(0.3f) }
    ) : this(
        relationNameStyle = relationStyle,
        relationValueStyle = relationStyle,
        powerNameStyle = powerStyle,
        powerValueStyle = powerStyle,
        relationModifier = relationModifier,
        powerModifier = powerModifier
    )
}

@Composable
fun CardDescription(info: CardDescriptionInfo) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = info.horizontalArrangement,
        modifier = info.modifier.fillMaxSize()
    ) {
        Column(modifier = info.splitter.relationModifier(this)) {
            AdvancedText(
                text = "${info.relationName} :",
                advancedStyle = info.splitter.relationNameStyle,
                autoResize = true,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(0.3f)
            )
            AdvancedText(
                text = info.relationValue,
                advancedStyle = info.splitter.relationValueStyle,
                autoResize = true,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(0.7f)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = info.splitter.powerModifier(this)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(0.3f)
            ) {
                AdvancedText(
                    text = "Power :",
                    advancedStyle = info.splitter.powerNameStyle,
                    autoResize = true
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(0.7f)
            ) {
                AdvancedText(
                    text = "${info.power}",
                    advancedStyle = info.splitter.powerValueStyle,
                    maxLines = 1,
                    autoResize = true,
                )
            }
        }
    }
}