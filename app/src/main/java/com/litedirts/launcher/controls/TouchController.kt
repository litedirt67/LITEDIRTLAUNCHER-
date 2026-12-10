package com.litedirts.launcher.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaSurfaceElevated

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
    onInputEvent: (InputDispatchEvent) -> Unit
) {
    val bgColor = NebulaSurfaceElevated.copy(alpha = (opacity * 0.72f).coerceIn(0.15f, 0.92f))
    val borderColor = NebulaAccent.copy(alpha = (opacity * 0.65f).coerceIn(0.2f, 0.9f))
    val textColor = Color.White.copy(alpha = opacity.coerceIn(0.3f, 1.0f))

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalWidth = maxWidth
        val totalHeight = maxHeight

        layout.buttons.forEach { btn ->
            val xOffset = totalWidth * btn.xPercent
            val yOffset = totalHeight * btn.yPercent

            Box(
                modifier = Modifier
                    .offset(x = xOffset, y = yOffset)
                    .size(width = btn.widthDp.dp, height = btn.heightDp.dp)
                    .background(bgColor, RoundedCornerShape(10.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .pointerInput(btn.id) {
                        detectTapGestures(
                            onPress = {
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
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = btn.label,
                    color = textColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
