package fr.android.geopeople.frontend.minigames.dinodash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import fr.android.geopeople.R

@Composable
fun ChasingTRexFront(
    isChasing: Boolean,
    chaseProgress: Float, // 0f = loin (petit), 1f = juste devant toi (énorme)
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "trex")

    // Stomp vertical (impact lourd quand il pose les pieds)
    val stomp by transition.animateFloat(
        initialValue = 0f,
        targetValue = -28f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stomp"
    )

    // "Squish" : le dino s'écrase un peu quand il atterrit
    val squish by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "squish"
    )

    // Léger balancement latéral (plus lent que le stomp)
    val sway by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    // Le dino grossit pour simuler qu'il se rapproche
    val approachScale = 0.55f + 0.95f * chaseProgress.coerceIn(0f, 1f)

    // Échelle finale = grossissement + petit "écrasement" pendant la course
    val finalScale = approachScale * (if (isChasing) squish else 1f)

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(R.drawable.trex_front),
            contentDescription = "T-Rex",
            modifier = Modifier
                .align(Alignment.Center)
                .offset(
                    x = if (isChasing) sway.dp else 0.dp,
                    y = if (isChasing) stomp.dp else 0.dp
                )
                .graphicsLayer {
                    scaleX = finalScale
                    scaleY = finalScale
                }
                .fillMaxSize()
        )
    }
}
