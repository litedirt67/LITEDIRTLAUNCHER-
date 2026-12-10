package com.litedirts.launcher.controls

import android.view.KeyEvent

object AndroidInputMapper {

    private val keyMap = mapOf(
        KeyEvent.KEYCODE_ESCAPE to 256,
        KeyEvent.KEYCODE_ENTER to 257,
        KeyEvent.KEYCODE_TAB to 258,
        KeyEvent.KEYCODE_DEL to 259,
        KeyEvent.KEYCODE_INSERT to 260,
        KeyEvent.KEYCODE_FORWARD_DEL to 261,
        KeyEvent.KEYCODE_DPAD_RIGHT to 262,
        KeyEvent.KEYCODE_DPAD_LEFT to 263,
        KeyEvent.KEYCODE_DPAD_DOWN to 264,
        KeyEvent.KEYCODE_DPAD_UP to 265,
        KeyEvent.KEYCODE_SPACE to 32,
        KeyEvent.KEYCODE_SHIFT_LEFT to 340,
        KeyEvent.KEYCODE_SHIFT_RIGHT to 344,
        KeyEvent.KEYCODE_CTRL_LEFT to 341,
        KeyEvent.KEYCODE_CTRL_RIGHT to 345,
        KeyEvent.KEYCODE_ALT_LEFT to 342,
        KeyEvent.KEYCODE_ALT_RIGHT to 346,
        KeyEvent.KEYCODE_F1 to 290,
        KeyEvent.KEYCODE_F2 to 291,
        KeyEvent.KEYCODE_F3 to 292,
        KeyEvent.KEYCODE_F4 to 293,
        KeyEvent.KEYCODE_F5 to 294,
        KeyEvent.KEYCODE_F11 to 300,
        KeyEvent.KEYCODE_W to 87,
        KeyEvent.KEYCODE_A to 65,
        KeyEvent.KEYCODE_S to 83,
        KeyEvent.KEYCODE_D to 68,
        KeyEvent.KEYCODE_E to 69,
        KeyEvent.KEYCODE_Q to 81,
        KeyEvent.KEYCODE_T to 84,
        KeyEvent.KEYCODE_F to 70,
        KeyEvent.KEYCODE_C to 67,
        KeyEvent.KEYCODE_V to 86,
        KeyEvent.KEYCODE_1 to 49,
        KeyEvent.KEYCODE_2 to 50,
        KeyEvent.KEYCODE_3 to 51,
        KeyEvent.KEYCODE_4 to 52,
        KeyEvent.KEYCODE_5 to 53,
        KeyEvent.KEYCODE_6 to 54,
        KeyEvent.KEYCODE_7 to 55,
        KeyEvent.KEYCODE_8 to 56,
        KeyEvent.KEYCODE_9 to 57
    )

    fun mapAndroidKeyToGlfw(androidKeyCode: Int): Int? = keyMap[androidKeyCode]

    fun formatGlfwKeyName(glfwKeyCode: Int, isMouseButton: Boolean): String {
        if (isMouseButton) {
            return when (glfwKeyCode) {
                0 -> "MOUSE_LEFT"
                1 -> "MOUSE_RIGHT"
                2 -> "MOUSE_MIDDLE"
                else -> "MOUSE_$glfwKeyCode"
            }
        }
        return when (glfwKeyCode) {
            256 -> "ESC"
            32 -> "SPACE"
            340 -> "LSHIFT"
            341 -> "LCTRL"
            292 -> "F3"
            294 -> "F5"
            -100 -> "KEYBOARD"
            in 65..90 -> glfwKeyCode.toChar().toString()
            in 48..57 -> glfwKeyCode.toChar().toString()
            else -> "KEY_$glfwKeyCode"
        }
    }
}
