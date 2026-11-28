package com.example.avelune.game.assets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.avelune.game.controller.Camera
import com.example.avelune.game.controller.GameController.MovementControlButton
import kotlinx.coroutines.isActive

enum class GameStatus {
    LOSE,
    WIN,
    PLAYING
}

@DslMarker
annotation class GameCanvasDsl

@GameCanvasDsl
class GameCanvasScope(val size: Size) {
    internal val entries = mutableListOf<WorldObject>()

    fun item(worldObject: WorldObject) {
        entries.add(worldObject)
    }

    fun items(worldObjects: List<WorldObject>) {
        entries.addAll(worldObjects)
    }

    internal fun resolve(viewRect: Rect = Rect.Zero): List<WorldObject> {
        if (viewRect == Rect.Zero || viewRect.width <= 0f) return entries
        return entries.filter { 
            val objRect = Rect(it.position, it.size)
            viewRect.overlaps(objRect)
        }
    }
}

@Composable
fun GameCanvas(
    levelParam: LevelParam,
    onJump: (Offset) -> Unit,
    onCollisionX: (left: Boolean, right: Boolean) -> Unit,
    onLevelComplete: (GameStatus) -> Unit = {},
    content: GameCanvasScope.() -> Unit
) {
    var lastTime by remember { mutableLongStateOf(-1L) }
    var cam by remember(levelParam) { mutableStateOf(Camera.fromLevel(levelParam)) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var jumpRequested by remember { mutableStateOf(false) }
    val tiltState = PhysicEngine.tiltState()

    val scope = remember(canvasSize, levelParam) {
        GameCanvasScope(canvasSize).apply(content)
    }

    LaunchedEffect(canvasSize, levelParam) {
        while (isActive) {
            if (canvasSize == Size.Zero) {
                withFrameNanos { }
                continue
            }
            withFrameNanos { currentTime ->
                if (lastTime < 0L) {
                    lastTime = currentTime
                    return@withFrameNanos
                }
                val dt = ((currentTime - lastTime) / 1_000_000_000f).coerceAtMost(0.033f)
                lastTime = currentTime

                val movement = (tiltState.value * PhysicEngine.WORLD_SPEED).coerceIn(
                    -PhysicEngine.WORLD_SPEED,
                    PhysicEngine.WORLD_SPEED
                )
                cam = cam.applyGravity(dt).move(movement)

                val currentViewRect = cam.viewRect(canvasSize)
                val visibleObjects = scope.resolve(currentViewRect)
                
                for (i in visibleObjects.indices) {
                    val obj = visibleObjects[i]
                    if (obj.collideCondition()) {
                        cam = cam.updateCollideY(obj)
                    }
                }
                for (i in visibleObjects.indices) {
                    val obj = visibleObjects[i]
                    if (obj.collideCondition()) {
                        cam = cam.updateCollideX(obj)
                    }
                }

                if (cam.gameStatus != GameStatus.PLAYING) {
                    onLevelComplete(cam.gameStatus)
                    return@withFrameNanos
                }

                if (jumpRequested) {
                    cam = cam.jump()
                    jumpRequested = false
                }

                onCollisionX(cam.canMoveLeft, cam.canMoveRight)
                cam = cam.copy(canMoveLeft = true, canMoveRight = true)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { size -> canvasSize = size.toSize() }
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        jumpRequested = true
                        onJump(it)
                    })
                }
        ) {
            drawRect(color = levelParam.backgroundColor())

            if (canvasSize != Size.Zero) {
                val pixelWidth = canvasSize.width
                val pixelHeight = canvasSize.height
                val scaleFactor = maxOf(pixelWidth / cam.worldSize.width, pixelHeight / cam.worldSize.height)
                
                val worldViewWidth = pixelWidth / scaleFactor
                val worldViewHeight = pixelHeight / scaleFactor

                scale(scaleFactor, pivot = Offset.Zero) {
                    translate(
                        left = worldViewWidth / 2f - (cam.position.x + cam.characterSize.width / 2f),
                        top = worldViewHeight / 2f - (cam.position.y + cam.characterSize.height / 2f)
                    ) {
                        val visibleObjects = scope.resolve(cam.viewRect(canvasSize))
                        drawAllWorldObject(visibleObjects)
                        drawCharacter(cam.characterSize, cam.position)
                    }
                }
            }
        }

        Row(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            MovementControlButton(
                camera = { cam },
                onCameraChange = { cam = it },
                canMove = { cam.canMoveLeft },
                value = -PhysicEngine.WORLD_SPEED,
                color = Color.Blue.copy(alpha = 0.5f),
                modifier = Modifier.size(50.dp)
            ) {
                Text("<-", color = Color.White)
            }
            MovementControlButton(
                camera = { cam },
                onCameraChange = { cam = it },
                canMove = { cam.canMoveRight },
                value = PhysicEngine.WORLD_SPEED,
                color = Color.Blue.copy(alpha = 0.5f),
                modifier = Modifier.size(50.dp)
            ) {
                Text("->", color = Color.White)
            }
        }
    }
}
