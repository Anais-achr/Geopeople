package fr.android.geopeople.frontend.map.assets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AdvancedStyle(
    val style: TextStyle = TextStyle(fontSize = 16.sp),
    val outline: AdvancedTextOutline = AdvancedTextOutline(),
    val shadow: Shadow? = null
)

data class AdvancedTextOutline(
    val color: Color = Color.Unspecified,
    val brush: Brush? = null,
    val width: TextUnit = TextUnit.Unspecified
) {
    constructor(brush: Brush, width: TextUnit) : this(
        color = Color.Unspecified,
        brush = brush,
        width = width
    ) {
    }

    constructor(color: Color, width: TextUnit) : this(color = color, brush = null, width = width)
}

@Composable
fun AdvancedText(
    text: String,
    modifier: Modifier = Modifier,
    autoResize: Boolean = false,
    style: TextStyle = TextStyle(),
    outline: AdvancedTextOutline = AdvancedTextOutline(),
    shadow: Shadow? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
) {
    val density = LocalDensity.current
    val strokeToUse = if (outline.width != TextUnit.Unspecified) {
        Stroke(
            width = with(density) { outline.width.toPx() * 2f },
            join = StrokeJoin.Round,
            cap = StrokeCap.Round
        )
    } else null

    val strokeStyle = style.copy(
        brush = outline.brush,
        shadow = shadow,
        drawStyle = strokeToUse
    )


    Box(modifier = modifier.wrapContentSize()) {

        if (strokeToUse != null) {
            BasicText(
                text = text,
                color = { if (outline.brush == null) outline.color else Color.Unspecified },
                modifier = modifier,
                style = strokeStyle,
                overflow = overflow,
                softWrap = softWrap,
                maxLines = maxLines,
                minLines = minLines,
                autoSize = if (autoResize) TextAutoSize.StepBased(2.sp, style.fontSize) else null

            )
        }
        BasicText(
            text = text,
            color = { if (outline.brush == null) style.color else Color.Unspecified },
            modifier = modifier,
            style = style,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            autoSize = if (autoResize) TextAutoSize.StepBased(2.sp, style.fontSize) else null,

            )
    }
}

@Composable
fun AdvancedText(
    text: String,
    modifier: Modifier = Modifier,
    advancedStyle: AdvancedStyle = AdvancedStyle(),
    autoResize: Boolean = false,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
) {
    AdvancedText(
        text = text,
        modifier = modifier,
        autoResize = autoResize,
        style = advancedStyle.style,
        outline = advancedStyle.outline,
        shadow = advancedStyle.shadow,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

@Preview(showBackground = true, widthDp = 300)
@Composable
fun AdvancedTextPreviews() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Simple text with color
        AdvancedText(
            text = "Simple Text",
            style = TextStyle(
                color = Color.Blue,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            ),
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Text with Outline
        AdvancedText(
            text = "Outline Text",
            style = TextStyle(
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black
            ),
            outline = AdvancedTextOutline(color = Color.Black, width = 2.sp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Text with Brush (Gradient)
        AdvancedText(
            text = "Gradient Text",
            style = TextStyle(
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                brush = Brush.horizontalGradient(listOf(Color.Red, Color.Yellow, Color.Green))
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Text with Shadow
        AdvancedText(
            text = "Shadow Text",
            style = TextStyle(
                color = Color.DarkGray,
                fontSize = 24.sp
            ),
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.5f),
                offset = Offset(4f, 4f),
                blurRadius = 8f
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 5. AutoResize Demo (Small Container)
        Box(
            modifier = Modifier
                .width(100.dp)
                .background(Color.LightGray)
        ) {
            AdvancedText(
                text = "This is a very long text that should resize",
                style = TextStyle(
                    fontSize = 20.sp,
                    color = Color.Black
                ),
                autoResize = true,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 6. Complex: Gradient + Outline + Shadow
        AdvancedText(
            text = "ULTIMATE",
            style = TextStyle(
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                brush = Brush.verticalGradient(listOf(Color.Cyan, Color.Blue))
            ),
            outline = AdvancedTextOutline(color = Color.DarkGray, width = 1.sp),
            shadow = Shadow(
                color = Color.Black,
                offset = Offset(2f, 2f),
                blurRadius = 4f
            )
        )
    }
}

@Preview(name = "AutoResize - Different Widths", showBackground = true)
@Composable
fun AdvancedTextAutoResizePreview() {
    Column(
        modifier = Modifier
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val longText = "Very long name that must fit"

        // Width 200dp
        Box(
            modifier = Modifier
                .width(200.dp)
                .background(Color.LightGray)
                .padding(4.dp)
        ) {
            AdvancedText(
                text = longText,
                autoResize = true,
                maxLines = 1,
                style = TextStyle(fontSize = 24.sp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Width 150dp
        Box(
            modifier = Modifier
                .width(150.dp)
                .background(Color.LightGray)
                .padding(4.dp)
        ) {
            AdvancedText(
                text = longText,
                autoResize = true,
                maxLines = 1,
                style = TextStyle(fontSize = 24.sp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Width 100dp
        Box(
            modifier = Modifier
                .width(100.dp)
                .background(Color.LightGray)
                .padding(4.dp)
        ) {
            AdvancedText(
                text = longText,
                autoResize = true,
                maxLines = 1,
                style = TextStyle(fontSize = 24.sp)
            )
        }
    }
}

@Preview(name = "AutoResize - MaxLines Comparison", showBackground = true)
@Composable
fun AdvancedTextMaxLinesPreview() {
    val description =
        "This is a long description that should stay on two lines maximum even if it means shrinking the font."

    Column(
        modifier = Modifier
            .width(150.dp)
            .padding(16.dp)
    ) {
        // Case: Max 1 line
        Box(
            modifier = Modifier
                .background(Color(0xFFEEEEEE))
                .padding(4.dp)
        ) {
            AdvancedText(
                text = "Short",
                autoResize = true,
                maxLines = 1,
                style = TextStyle(fontSize = 18.sp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Case: 2 lines allowed
        Box(
            modifier = Modifier
                .height(60.dp)
                .background(Color(0xFFDDDDDD))
                .padding(4.dp)
        ) {
            AdvancedText(
                text = description,
                autoResize = true,
                maxLines = 2,
                style = TextStyle(fontSize = 18.sp)
            )
        }
    }
}

