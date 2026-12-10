package com.litedirts.launcher.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassBevelShadow
import com.litedirts.launcher.ui.theme.GlassDropShadow
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassSurfaceTint
import com.litedirts.launcher.ui.theme.GlassTextPrimary

data class InputDispatchEvent(
    val buttonId: String,
    val label: String,
    val keyCode: Int,
    val isMouseButton: Boolean,
    val isPressed: Boolean
)

@Composable
fun TouchControllerOverlay(
    layout: ControlLayout,
    opacity: Float,
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    onMoveButton: ((buttonId: String, newXPercent: Float, newYPercent: Float) -> Unit)? = null,
    onInputEvent: (InputDispatchEvent) -> Unit
) {
    val alpha = opacity.coerceIn(0.25f, 0.98f)
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        layout.buttons.forEach { btn ->
            var pressed by remember(btn.id) { mutableStateOf(false) }
            val xOffset = maxWidth * btn.xPercent
            val yOffset = maxHeight * btn.yPercent

            val fill = if (pressed) {
                Brush.verticalGradient(
                    listOf(GlassAccent.copy(alpha = alpha), GlassAccent.copy(alpha = alpha * 0.78f))
                )
            } else {
                Brush.verticalGradient(
                    listOf(GlassSurfaceLight.copy(alpha = alpha * 0.92f), GlassSurfaceTint.copy(alpha = alpha * 0.76f))
                )
            }

            val rim = if (editMode) {
                Brush.linearGradient(listOf(GlassAccent, GlassHighlightBright))
            } else {
                Brush.linearGradient(listOf(GlassHighlightBright.copy(alpha = alpha), GlassBevelShadow.copy(alpha = alpha * 0.65f)))
            }

            Box(
                modifier = Modifier
                    .offset(x = xOffset, y = yOffset)
                    .size(width = btn.widthDp.dp, height = btn.heightDp.dp)
                    .shadow(4.dp, CircleShape, ambientColor = GlassDropShadow.copy(alpha = 0.35f))
                    .clip(CircleShape)
                    .background(fill, CircleShape)
                    .border(if (editMode) 1.8.dp else 1.2.dp, rim, CircleShape)
                    .pointerInput(btn.id, editMode, btn.xPercent, btn.yPercent) {
                        if (editMode && onMoveButton != null) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxPct = dragAmount.x / totalWidthPx
                                val dyPct = dragAmount.y / totalHeightPx
                                onMoveButton(btn.id, btn.xPercent + dxPct, btn.yPercent + dyPct)
                            }
                        } else {
                            detectTapGestures(
                                onPress = {
                                    pressed = true
                                    onInputEvent(
                                        InputDispatchEvent(
                                            buttonId = btn.id,
                                            label = btn.label,
                                            keyCode = btn.keyCode,
                                            isMouseButton = btn.isMouseButton,
                                            isPressed = true
                                        )
                                    )
                                    tryAwaitRelease()
                                    pressed = false
                                    onInputEvent(
                                        InputDispatchEvent(
                                            buttonId = btn.id,
                                            label = btn.label,
                                            keyCode = btn.keyCode,
                                            isMouseButton = btn.isMouseButton,
                                            isPressed = false
                                        )
                                    )
                                }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = btn.label,
                    color = if (pressed) Color.White else GlassTextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
