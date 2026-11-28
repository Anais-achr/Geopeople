package fr.android.geopeople.frontend.minigames.memory

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import fr.android.geopeople.R

@Composable
fun GoldroidDisplayer(message: String, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.blobid0),
        contentDescription = message,
        modifier = modifier,
    )
}