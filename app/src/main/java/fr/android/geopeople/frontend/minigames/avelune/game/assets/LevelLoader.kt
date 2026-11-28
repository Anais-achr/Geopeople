package com.example.avelune.game.assets

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.util.fastJoinToString

data class ThresholdValue(val value: Float, val isPercent: Boolean)

infix fun Float.percentage(isPercent: Boolean): ThresholdValue = ThresholdValue(this, isPercent)

data class Palette(val darkColor: Color, val lightColor: Color)
infix fun Color.to(color: Color): Palette = Palette(this, color)

data class LevelInfo(val levelParam: LevelParam, val objects: List<WorldObject>)

data class LevelParam(
    val levelName: String = "Unknown",
    val startPos: Offset = Offset(0f, 0f),
    val heroSize: Size = Size(40f, 60f),
    val mapLimit: Size = Size(800f, 450f),
    val backgroundColor: () -> Color = { Color.Cyan },
    val rectPalette: Palette? = null
)

data class RawLevel(
    val levelParam: LevelParam,
    val rawObjects: List<RawObject>
)

enum class ObjectType {
    RECT, LIGHT, DARK, FLAG, DEATHZONE
}

data class RawObject(
    val type: ObjectType,
    val size: Size,
    val position: Offset,
    val color: Color = Color.Green,
    val thresholdValue: ThresholdValue = 500f percentage false,
)

object LevelLoader {
    fun load(context: Context, fileId: Int): String {
        return context.resources.openRawResource(fileId).bufferedReader().use { it.readText() }
    }

    fun parse(text: String): RawLevel {
        val lines = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") }

        var levelName = "Unknown"
        var startPos = Offset(0f, 0f)
        var mapLimit = Size(800f, 450f)
        var backgroundColor = Color(0xFF1A1A2E)
        var heroSize = Size(40f, 60f)
        var sensorLimit = -1f percentage false
        var paletteColors: Palette? = null

        val rawObjects = mutableListOf<RawObject>()
        var isInObjects = false

        for (line in lines) {
            if (line == "---") {
                isInObjects = true
                continue
            }
            val parts = line.split(" ").filter { it.isNotBlank() }
            if (parts.isEmpty()) continue

            if (!isInObjects) {
                when (parts[0].uppercase()) {
                    "LEVEL" -> levelName = parts.drop(1).fastJoinToString(" ")
                    "LIMIT" -> mapLimit = Size(parts[1].toFloat(), parts[2].toFloat())
                    "HEROSIZE" -> heroSize = Size(parts[1].toFloat(), parts[2].toFloat())
                    "PALETTE" -> paletteColors = parseColor(parts[1]) to parseColor(parts[2])
                    "SENSORLIMIT" -> sensorLimit = parseThresholdValue(parts[1])
                    "START" -> startPos = Offset(parts[1].toFloat(), parts[2].toFloat())
                    "BG" -> backgroundColor = parseColor(parts[1])
                }
                continue
            }

            val type = parts[0].uppercase()
            val w = parts[1].toFloat()
            val h = parts[2].toFloat()
            val x = parts[3].toFloat()
            val y = parts[4].toFloat()

            val size = Size(w, h)
            val pos = Offset(x, y)
            when (type) {
                "RECT" -> rawObjects.add(
                    RawObject(
                        type = ObjectType.RECT,
                        size = size,
                        position = pos,
                        color = parseColor(parts[5]),
                        thresholdValue = if (sensorLimit.value > 0) sensorLimit else PhysicEngine.DEFAULT_LIGHT_DARK_LIMIT percentage false
                    )
                )
                "FLAG" -> rawObjects.add(RawObject(ObjectType.FLAG, size, pos, parseColor(parts[5])))
                "LIGHT" -> {
                    val thresholdValue = parseThresholdValue(parts.getOrNull(6))
                    rawObjects.add(RawObject(ObjectType.LIGHT, size, pos, parseColor(parts[5]), thresholdValue))
                }
                "DARK" -> {
                    val thresholdValue = parseThresholdValue(parts.getOrNull(6))
                    rawObjects.add(RawObject(ObjectType.DARK, size, pos, parseColor(parts[5]), thresholdValue))
                }
                "DEATHZONE" -> rawObjects.add(RawObject(ObjectType.DEATHZONE, size, pos, parseColor(parts[5])))
            }
        }
        return RawLevel(
            LevelParam(levelName, startPos, heroSize, mapLimit, { backgroundColor }, paletteColors),
            rawObjects
        )
    }

    fun resolve(raw: RawLevel, averageLuminosity: Float = -1f, getCurrentLuminosity: () -> Float): LevelInfo {
        val worldObjects = mutableListOf<WorldObject>()
        val minThreshold = 0.5f

        val baseThreshold = if (averageLuminosity >= 0f) averageLuminosity else PhysicEngine.DEFAULT_LIGHT_DARK_LIMIT

        // ✅ Une seule évaluation partagée — backgroundColor et adaptiveRect lisent le même état
        val isDark: () -> Boolean = { getCurrentLuminosity() < baseThreshold }

        val finLevelParam = if (raw.levelParam.rectPalette != null) {
            raw.levelParam.copy(backgroundColor = {
                if (isDark()) raw.levelParam.rectPalette.darkColor
                else raw.levelParam.rectPalette.lightColor
            })
        } else raw.levelParam

        for (rawObject in raw.rawObjects) {
            val finalThreshold = when {
                rawObject.thresholdValue.value == PhysicEngine.DEFAULT_LIGHT_DARK_LIMIT && averageLuminosity >= 0f ->
                    baseThreshold.coerceAtLeast(minThreshold)
                rawObject.thresholdValue.isPercent && averageLuminosity >= 0f ->
                    (averageLuminosity * (rawObject.thresholdValue.value / 100f)).coerceAtLeast(minThreshold)
                else -> rawObject.thresholdValue.value.coerceAtLeast(minThreshold)
            }

            when (rawObject.type) {
                ObjectType.RECT -> worldObjects.add(
                    if (raw.levelParam.rectPalette != null) {
                        // ✅ On passe isDark au lieu de getCurrentLuminosity + threshold
                        WorldObject.adaptiveRect(rawObject.size, rawObject.position, isDark, raw.levelParam.rectPalette)
                    } else {
                        WorldObject(rawObject.size, rawObject.position, rawObject.color)
                    }
                )
                ObjectType.FLAG -> worldObjects.add(WorldObject.flag(rawObject.size, rawObject.position, rawObject.color))
                ObjectType.LIGHT -> worldObjects.add(WorldObject.platformLIGHT(rawObject.size, rawObject.position, getCurrentLuminosity, rawObject.color, finalThreshold))
                ObjectType.DARK -> worldObjects.add(WorldObject.platformDARK(rawObject.size, rawObject.position, getCurrentLuminosity, rawObject.color, finalThreshold))
                ObjectType.DEATHZONE -> worldObjects.add(WorldObject.deathZone(rawObject.size, rawObject.position, rawObject.color))
            }
        }
        return LevelInfo(finLevelParam, worldObjects)
    }
}

private fun parseColor(hex: String): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = when (clean.length) {
            6 -> (0xFF000000 or clean.toLong(16)).toInt()
            8 -> clean.toLong(16).toInt()
            else -> Color.Red.toArgb()
        }
        Color(colorInt)
    } catch (e: Exception) {
        Color.Red
    }
}

private fun parseThresholdValue(text: String?): ThresholdValue {
    return if (text != null) {
        if (text.endsWith("%")) text.removeSuffix("%").toFloat() percentage true
        else text.toFloat() percentage false
    } else PhysicEngine.DEFAULT_LIGHT_DARK_LIMIT percentage false
}
