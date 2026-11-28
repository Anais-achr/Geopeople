package com.example.avelune.game.controller

import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.avelune.game.assets.GameStatus
import com.example.avelune.game.assets.LevelInfo
import com.example.avelune.game.assets.LevelParam
import com.example.avelune.game.assets.PhysicEngine
import com.example.avelune.game.assets.PhysicEngine.GRAVITY
import com.example.avelune.game.assets.WorldObject

data class Camera(
    val position: Offset = Offset(0f,0f),
    val worldSize: Size = Size(2000f,2000f),
    val characterSize: Size = Size(40f,60f),
    val velocity: Offset = Offset(50f,0f),
    val canMoveLeft: Boolean = true,
    val canMoveRight: Boolean = true,
    val isOnGround: Boolean = false,
    val gameStatus: GameStatus = GameStatus.PLAYING
){
    fun move(value: Float) = copy(position = position.copy(x = (position.x + value).coerceIn(0f,worldSize.width)))
    fun applyGravity(dt: Float) : Camera{
        if (gameStatus == GameStatus.LOSE) return this
        val newVy  = velocity.y + GRAVITY.y * dt
        val newY   = position.y + newVy * dt
        if (newY > worldSize.height) return copy(gameStatus = GameStatus.LOSE)
        return copy(
            position   = position.copy(y = newY.coerceAtLeast(0f)),
            velocity   = velocity.copy(y = newVy),
            isOnGround = false
        )

    }
    companion object {
        fun fromLevel(paramLevel: LevelParam) = Camera(
            position = paramLevel.startPos,
            worldSize = paramLevel.mapLimit,
            characterSize = Size(
                paramLevel.heroSize.width,
                paramLevel.heroSize.height
            )
        )
    }
    fun updateCollideY(worldObject: WorldObject): Camera {

        val result = PhysicEngine.sat(
            position, characterSize,
            worldObject.position, worldObject.size
        )
        if (!result.colliding) return this
        if (result.normale != PhysicEngine.Normale.UP &&
            result.normale != PhysicEngine.Normale.DOWN) return this

        return worldObject.onCollide(this, result, worldObject)
    }


    fun updateCollideX(worldObject: WorldObject): Camera {

        val charRect = Rect(position, characterSize)
        val objRect  = Rect(worldObject.position, worldObject.size)
        if (!charRect.overlaps(objRect)) return this

        val dLeft  = charRect.right - objRect.left
        val dRight = objRect.right  - charRect.left

        val result = if (dLeft < dRight) {
            PhysicEngine.SATResult(true, PhysicEngine.Normale.LEFT,  dLeft,  Offset(-dLeft,  0f))
        } else {
            PhysicEngine.SATResult(true, PhysicEngine.Normale.RIGHT, dRight, Offset(+dRight, 0f))
        }

        return worldObject.onCollide(this, result, worldObject)
    }


    fun jump(): Camera {
        if (!isOnGround) return this
        return copy(velocity = velocity.copy(y = -PhysicEngine.JUMP_FORCE), isOnGround = false)
    }
    fun viewRect(canvasSize: Size): Rect {
        val scale   = maxOf(canvasSize.width / worldSize.width, canvasSize.height / worldSize.height)
        val halfW   = canvasSize.width  / scale / 2f
        val halfH   = canvasSize.height / scale / 2f
        val centerX = position.x + characterSize.width  / 2f
        val centerY = position.y + characterSize.height / 2f
        return Rect(
            left   = centerX - halfW,
            top    = centerY - halfH,
            right  = centerX + halfW,
            bottom = centerY + halfH
        )
    }


}