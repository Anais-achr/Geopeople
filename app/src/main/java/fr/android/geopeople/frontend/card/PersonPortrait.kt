package fr.android.geopeople.frontend.card

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import fr.android.geopeople.R

@Composable
fun PersonPortrait(
    personName: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    @DrawableRes placeholderId: Int = R.drawable.ic_launcher_background,
) {
    var bitmap by remember(personName) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(personName) {
        bitmap = PersonWikiLoader.loadBitmap(personName)
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = personName,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(placeholderId),
            contentDescription = personName,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}
