package com.example.avelune.game.assets

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

@Suppress("unused")
enum class Direction(val normale:Offset) {
    RIGHT(Offset(1f,0f)),
    LEFT(Offset(-1f,0f)),
    NONE(Offset.Zero)
}

data class GameCharacter(
    val size: Size = Size(100f,200f),
    val position: Offset = Offset(0f, 0f),
    val velocity: Offset = Offset(0f, 0f),
    val speed: Float = 1000f,
    val jumpForce: Offset = Offset(0f,-400f),
    val isOnGround: Boolean = false,
    val canMoveLeft: Boolean = true,
    val canMoveRight: Boolean = true
)

/**
 * Version optimisée pour les performances.
 * Prend la position en paramètre pour être dessinée dans le repère du monde.
 */
fun DrawScope.drawCharacter(characterSize: Size, position: Offset) {
    // Corps principal
    drawRect(
        color = Color.Red,
        topLeft = position,
        size = characterSize
    )
    
    // Direction (œil ou détail simple)
    val eyeSize = characterSize.width * 0.2f
    drawRect(
        color = Color.White,
        topLeft = Offset(
            position.x + characterSize.width * 0.7f - eyeSize/2, 
            position.y + characterSize.height * 0.2f
        ),
        size = Size(eyeSize, eyeSize)
    )
}
