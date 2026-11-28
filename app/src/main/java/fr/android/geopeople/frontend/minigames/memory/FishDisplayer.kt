package fr.android.geopeople.frontend.minigames.memory

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale

@Composable
fun FishDisplayer(fish: Fish, modifier: Modifier= Modifier){
    val bitmap=getAssetImage("fishes/${fish.filename}")
    if(bitmap!=null) {
        Image(bitmap = bitmap,contentDescription = fish.fish,contentScale = ContentScale.Fit, modifier = modifier)
    }else{
        Box(modifier = modifier.background(Color.Yellow))
    }
}