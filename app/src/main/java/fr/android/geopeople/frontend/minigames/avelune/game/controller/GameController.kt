package com.example.avelune.game.controller


import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.avelune.game.assets.GameCharacter
import com.example.avelune.game.assets.LevelParam
import com.example.avelune.game.assets.PhysicEngine
import com.example.avelune.game.assets.PhysicEngine.GRAVITY
import com.example.avelune.game.assets.WorldObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


object GameController {
    @Composable
    fun MovementControlButton(
        camera: () -> Camera,
        onCameraChange: (Camera) -> Unit,
        modifier: Modifier = Modifier,
        canMove:(Camera) -> Boolean = { true },
        value: Float = 50f,
        color: Color = Color.White,
        elevation: CardElevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        content: @Composable (RowScope.() -> Unit)
    ){
        val coroutineScope = rememberCoroutineScope()
        Card(
            Modifier.pointerInput(Unit) {
            detectTapGestures(onPress = {
                val job = coroutineScope.launch {
                    while (true) {
                        val newCamera = camera().move(value)
                        if(canMove(newCamera)){
                            onCameraChange(newCamera)
                        }

                        delay(32L)
                    }
                }
                tryAwaitRelease()
                job.cancel()
            })
        }.then(modifier),
            colors = CardDefaults.cardColors(color),
            elevation = elevation,
            ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.background(Color.Transparent).fillMaxSize()

            ) {
                content()
            }
        }
    }
}