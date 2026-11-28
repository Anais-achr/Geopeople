package com.example.avelune.game.assets

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.avelune.game.controller.Camera

typealias WorldObjectDrawer = DrawScope.(WorldObject) -> Unit

fun defaultCollisionBehavior(cam: Camera, result: PhysicEngine.SATResult, obj: WorldObject): Camera {
    return when (result.normale) {
        PhysicEngine.Normale.UP -> cam.copy(
            position = cam.position.copy(y = obj.position.y - cam.characterSize.height),
            velocity = cam.velocity.copy(y = 0f),
            isOnGround = true
        )
        PhysicEngine.Normale.DOWN -> cam.copy(
            position = cam.position.copy(y = obj.position.y + obj.size.height),
            velocity = cam.velocity.copy(y = 0f)
        )
        PhysicEngine.Normale.LEFT -> cam.copy(
            position = cam.position.copy(x = obj.position.x - cam.characterSize.width),
            canMoveRight = false
        )
        PhysicEngine.Normale.RIGHT -> cam.copy(
            position = cam.position.copy(x = obj.position.x + obj.size.width),
            canMoveLeft = false
        )
        else -> cam
    }
}

fun spawnSafeBehavior(
    cam: Camera,
    result: PhysicEngine.SATResult,
    obj: WorldObject
): Camera {
    if (!result.colliding) return cam

    val charRect = Rect(cam.position, cam.characterSize)
    val objRect = Rect(obj.position, obj.size)
    val charCenter = Offset(
        cam.position.x + cam.characterSize.width / 2f,
        cam.position.y + cam.characterSize.height / 2f
    )

    if (!objRect.contains(charCenter)) return defaultCollisionBehavior(cam, result, obj)

    val dTop = charRect.bottom - objRect.top
    val dBottom = objRect.bottom - charRect.top
    val dLeft = charRect.right - objRect.left
    val dRight = objRect.right - charRect.left

    val ejectResult = when {
        dTop <= dBottom && dTop <= dLeft && dTop <= dRight ->
            PhysicEngine.SATResult(true, PhysicEngine.Normale.UP, dTop, Offset(0f, -dTop))
        dBottom <= dLeft && dBottom <= dRight ->
            PhysicEngine.SATResult(true, PhysicEngine.Normale.DOWN, dBottom, Offset(0f, +dBottom))
        dLeft <= dRight ->
            PhysicEngine.SATResult(true, PhysicEngine.Normale.LEFT, dLeft, Offset(-dLeft, 0f))
        else ->
            PhysicEngine.SATResult(true, PhysicEngine.Normale.RIGHT, dRight, Offset(+dRight, 0f))
    }

    return defaultCollisionBehavior(cam, ejectResult, obj)
}

data class WorldObject(
    val size: Size,
    val position: Offset = Offset(0f, 0f),
    val color: Color = Color.Red,
    val isFlag: Boolean = false,
    val onCollide: (cam: Camera, result: PhysicEngine.SATResult, self: WorldObject) -> Camera =
        { cam, result, self -> defaultCollisionBehavior(cam, result, self) },
    val collideCondition: () -> Boolean = { true },
    val drawer: WorldObjectDrawer = { defaultDrawer(it) },
) {
    override fun toString(): String {
        return "$this: $position"
    }

    companion object
}

private fun DrawScope.defaultDrawer(obj: WorldObject) {
    val cornerRadius = 4f
    // Simple design: Rectangle avec un petit liseré pour la profondeur
    // Beaucoup plus performant que le Neumorphisme sur mobile
    drawRoundRect(
        color = obj.color,
        topLeft = obj.position,
        size = obj.size,
        cornerRadius = CornerRadius(cornerRadius)
    )
    // Petit effet de brillance sur le dessus
    drawRect(
        color = Color.White.copy(alpha = 0.15f),
        topLeft = obj.position,
        size = Size(obj.size.width, obj.size.height * 0.1f)
    )
}

fun Color.darken(factor: Float): Color =
    Color(ColorUtils.blendARGB(toArgb(), 0xFF000000.toInt(), factor))

fun Color.lighten(factor: Float): Color =
    Color(ColorUtils.blendARGB(toArgb(), 0xFFFFFFFF.toInt(), factor))

private fun DrawScope.ghostDrawer(obj: WorldObject) {
    drawRoundRect(
        color = obj.color,
        topLeft = obj.position,
        size = obj.size,
        cornerRadius = CornerRadius(4f),
        style = Stroke(
            width = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )
    )
}

fun DrawScope.drawAllWorldObject(worldObjects: List<WorldObject>) {
    // Utilisation d'une boucle indexée pour éviter les itérateurs
    for (i in worldObjects.indices) {
        val obj = worldObjects[i]
        obj.drawer(this, obj)
    }
}

fun WorldObject.Companion.adaptiveRect(
    size: Size,
    position: Offset,
    isDark: () -> Boolean,
    palette: Palette,
): WorldObject = WorldObject(
    size = size,
    position = position,
    color = palette.darkColor,
    drawer = { obj ->
        val dark = isDark()
        val baseColor = if (dark) palette.darkColor else palette.lightColor
        val invertColor = if (dark) palette.lightColor else palette.darkColor

        // Couleurs des ombres adaptées au thème

        val cornerRadius = CornerRadius(12f)

        // ── Ombre basse-droite (ombre) ───────────────────────────────


        // ── Surface principale ───────────────────────────────────────
        drawRoundRect(
            color = baseColor,
            topLeft = obj.position,
            size = obj.size,
            cornerRadius = cornerRadius,
        )
        drawRoundRect(
            color = invertColor,
            topLeft = obj.position,
            size = obj.size,
            cornerRadius = cornerRadius,
            style = Stroke(4f)
        )

    }
)

fun WorldObject.Companion.platformLIGHT(
    size: Size,
    position: Offset,
    getCurrentLuminosity: () -> Float,
    color: Color = Color.Gray,
    thresholdValue: Float = 500f,
): WorldObject = WorldObject(
    size = size,
    position = position,
    color = color,
    collideCondition = { getCurrentLuminosity() > thresholdValue },
    onCollide = { cam, result, self -> spawnSafeBehavior(cam, result, self) },
    drawer = {
        if (getCurrentLuminosity() > thresholdValue) defaultDrawer(it)
        else ghostDrawer(it)
    }
)

fun WorldObject.Companion.platformDARK(
    size: Size,
    position: Offset,
    getCurrentLuminosity: () -> Float,
    color: Color = Color.Black,
    thresholdValue: Float = 500f,
): WorldObject = WorldObject(
    size = size,
    position = position,
    color = color,
    collideCondition = { getCurrentLuminosity() < thresholdValue },
    onCollide = { cam, result, self -> spawnSafeBehavior(cam, result, self) },
    drawer = {
        if (getCurrentLuminosity() < thresholdValue) defaultDrawer(it)
        else ghostDrawer(it)
    }
)

fun WorldObject.Companion.flag(
    size: Size,
    position: Offset,
    color: Color = Color.Yellow,
): WorldObject = WorldObject(
    size = size,
    position = position,
    color = color,
    onCollide = { cam, _, _ -> cam.copy(gameStatus = GameStatus.WIN) })

fun WorldObject.Companion.deathZone(
    size: Size,
    position: Offset,
    color: Color = Color.Red,
): WorldObject = WorldObject(
    size = size,
    position = position,
    color = color,
    onCollide = { cam, _, _ -> cam.copy(gameStatus = GameStatus.LOSE) })
