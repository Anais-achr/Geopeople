package fr.android.geopeople.frontend.map

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import fr.android.geopeople.frontend.map.cards.RelationLabels

private const val PIN_WIDTH = 40
private const val PIN_HEIGHT = 55
private const val PAD_SIDE = 22
private const val PAD_TOP = 16
private const val PAD_BOTTOM = 28

/** Pointe du pin (fraction Y) pour l’ancre osmdroid — pas le bas du bitmap. */
fun markerAnchorY(): Float {
    val tipY = PAD_TOP + PIN_HEIGHT
    val bitmapH = PAD_TOP + PIN_HEIGHT + PAD_BOTTOM
    return tipY.toFloat() / bitmapH
}

fun createMarkerDrawable(context: Context, color: Int, showCheck: Boolean = false): Drawable {
    val bitmapW = PIN_WIDTH + PAD_SIDE * 2
    val bitmapH = PAD_TOP + PIN_HEIGHT + PAD_BOTTOM

    val bitmap = createBitmap(bitmapW, bitmapH)
    val canvas = Canvas(bitmap)

    val cx = bitmapW / 2f
    val circleR = PIN_WIDTH / 2f
    val circleCy = PAD_TOP + circleR
    val tipY = (PAD_TOP + PIN_HEIGHT).toFloat()

    val pinPath = Path().apply {
        moveTo(cx - 8f, PAD_TOP + PIN_WIDTH * 0.85f)
        lineTo(cx + 8f, PAD_TOP + PIN_WIDTH * 0.85f)
        lineTo(cx, tipY)
        close()
    }

    // Ombre au sol sous la pointe (dans la marge basse du bitmap)
    val groundShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = Color.argb(90, 0, 0, 0)
        maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.drawOval(cx - 16f, tipY + 2f, cx + 16f, tipY + 16f, groundShadow)

    // Corps du marqueur + drop shadow
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        setShadowLayer(12f, 0f, 6f, Color.argb(150, 0, 0, 0))
    }
    canvas.drawCircle(cx, circleCy, circleR, bodyPaint)
    canvas.drawPath(pinPath, bodyPaint)

    val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (showCheck) {
        detailPaint.color = Color.WHITE
        detailPaint.style = Paint.Style.STROKE
        detailPaint.strokeWidth = 3.5f
        detailPaint.strokeCap = Paint.Cap.ROUND
        val check = Path()
        check.moveTo(cx - 7f, circleCy)
        check.lineTo(cx - 2f, circleCy + 5f)
        check.lineTo(cx + 7f, circleCy - 6f)
        canvas.drawPath(check, detailPaint)
    } else {
        detailPaint.color = Color.WHITE
        canvas.drawCircle(cx, circleCy, PIN_WIDTH / 6f, detailPaint)
    }

    return bitmap.toDrawable(context.resources)
}

fun markerColorForRelation(relationName: String): Int {
    return when (RelationLabels.canonicalType(relationName)) {
        "naissance" -> "#80CBC4".toColorInt() // turquoise
        "deces" -> "#EF9A9A".toColorInt()      // rouge
        "residence" -> "#90CAF9".toColorInt()   // bleu
        "sepulture" -> "#CE93D8".toColorInt()  // violet
        "travail" -> "#FFCC80".toColorInt()    // orange
        "scolarite" -> "#A5D6A7".toColorInt() // vert
        "autre" -> "#B0BEC5".toColorInt()     // gris
        else -> if (relationName.startsWith("rel_", ignoreCase = true)) {
            "#B39DDB".toColorInt()            // lilas : relations Wikidata non classées
        } else {
            "#B0BEC5".toColorInt()
        }
    }
}
