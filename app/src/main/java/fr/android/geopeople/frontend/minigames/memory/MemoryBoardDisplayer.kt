package fr.android.geopeople.frontend.minigames.memory

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

@Composable
fun MemoryBoardDisplayer(
    cards: List<MemoryCard>,
    visibility: BooleanArray,
    aspectRatio: Float,
    onCardClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(visibility.size == cards.size) { "visibility must have same size as cards" }
    if (cards.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val best = rememberBestGrid(
            cardCount = cards.size,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            desiredAspectRatio = aspectRatio,
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var index = 0
            repeat(best.rows) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(best.cols) {
                        val capturedIndex = index
                        if (capturedIndex < cards.size) {
                            MemoryCardCell(
                                card = cards[capturedIndex],
                                visible = visibility[capturedIndex],
                                aspectRatio = aspectRatio,
                                onClick = {
                                    Log.d("Memory", "clic cellule $capturedIndex")
                                    onCardClick(capturedIndex)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f))
                        }
                        index++
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryCardCell(
    card: MemoryCard,
    visible: Boolean,
    aspectRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(2.dp).fillMaxSize(),contentAlignment = Alignment.Center,
    ) {
        val cardModifier = Modifier.sizeIn(minWidth = 40.dp, minHeight = 40.dp).aspectRatio(aspectRatio, matchHeightConstraintsFirst = false).clickable { onClick() }
        if (visible) {
            FishDisplayer(
                fish = card.fish,
                modifier = cardModifier,
            )
        } else {
            Box(
                modifier = cardModifier.background(Color(0xFFBDBDBD)),
            )
        }
    }
}

private data class Grid(val rows: Int, val cols: Int)

private fun rememberBestGrid(
    cardCount: Int,
    maxWidth: Dp,
    maxHeight: Dp,
    desiredAspectRatio: Float,
): Grid {
    val widthPx = maxWidth.value.toDouble().coerceAtLeast(1.0)
    val heightPx = maxHeight.value.toDouble().coerceAtLeast(1.0)

    var best = Grid(rows = 1, cols = cardCount)
    var bestScore = Double.POSITIVE_INFINITY

    val minCols = 2
    val maxCols = max(2, min(cardCount, 10))

    for (cols in minCols..maxCols) {
        val rows = ceil(cardCount / cols.toDouble()).toInt()
        val cellW = widthPx / cols
        val cellH = heightPx / rows
        val actual = cellW / cellH
        val aspectError = abs(ln(actual / desiredAspectRatio.toDouble()))
        val emptyCells = rows * cols - cardCount
        val emptyPenalty = emptyCells * 0.08
        val score = aspectError + emptyPenalty
        if (score < bestScore) {
            bestScore = score
            best = Grid(rows = rows, cols = cols)
        }
    }

    return best
}