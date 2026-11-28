package fr.android.geopeople.frontend.minigames.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.ranges.coerceAtLeast
import kotlin.ranges.coerceIn
import kotlin.ranges.rangeTo
import kotlin.text.format

@Composable
fun MemorySettingsScreen(
    maxPairs: Int,
    initialPairs: Int = kotlin.comparisons.minOf(8, maxPairs),
    modifier: Modifier = Modifier,
    onStart: (pairCount: Int) -> Unit,
) {
    val safeMax = maxPairs.coerceAtLeast(2)
    var sliderValue by remember { mutableFloatStateOf(initialPairs.coerceIn(2, safeMax).toFloat()) }
    val pairCount = sliderValue.roundToInt().coerceIn(2, safeMax)

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Memory — Réglages",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Nombre de paires: $pairCount",
            style = MaterialTheme.typography.titleMedium,
        )
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            valueRange = 2f..safeMax.toFloat(),
            steps = (safeMax - 2).coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = { onStart(pairCount) }) {
                Text("Jouer")
            }
        }
    }
}

@Composable
fun MemoryEndScreen(
    pairsFound: Int,
    elapsedMs: Long,
    modifier: Modifier = Modifier,
    onRestart: () -> Unit,
) {
    val seconds = elapsedMs / 1000.0
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Partie terminée",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Paires trouvées: $pairsFound",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Temps: %.1f s".format(seconds),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Carte capturée…",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

