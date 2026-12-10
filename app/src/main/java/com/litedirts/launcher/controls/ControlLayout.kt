package com.litedirts.launcher.controls

import com.litedirts.launcher.core.storage.StorageManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ControlButtonSpec(
    val id: String,
    val label: String,
    val keyCode: Int,
    val isMouseButton: Boolean = false,
    val xPercent: Float,
    val yPercent: Float,
    val widthDp: Int = 56,
    val heightDp: Int = 56
)

data class ControlLayout(
    val name: String,
    val buttons: List<ControlButtonSpec>
) {
    fun toJson(): JSONObject {
        val arr = JSONArray()
        buttons.forEach { btn ->
            arr.put(JSONObject().apply {
                put("id", btn.id)
                put("label", btn.label)
                put("keyCode", btn.keyCode)
                put("isMouseButton", btn.isMouseButton)
                put("xPercent", btn.xPercent.toDouble())
                put("yPercent", btn.yPercent.toDouble())
                put("widthDp", btn.widthDp)
                put("heightDp", btn.heightDp)
            })
        }
        return JSONObject().apply {
            put("name", name)
            put("buttons", arr)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): ControlLayout {
            val name = json.optString("name", "Default")
            val arr = json.optJSONArray("buttons") ?: JSONArray()
            val list = mutableListOf<ControlButtonSpec>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ControlButtonSpec(
                        id = obj.getString("id"),
                        label = obj.getString("label"),
                        keyCode = obj.getInt("keyCode"),
                        isMouseButton = obj.optBoolean("isMouseButton", false),
                        xPercent = obj.getDouble("xPercent").toFloat(),
                        yPercent = obj.getDouble("yPercent").toFloat(),
                        widthDp = obj.optInt("widthDp", 56),
                        heightDp = obj.optInt("heightDp", 56)
                    )
                )
            }
            return ControlLayout(name = name, buttons = list)
        }

        fun defaultLayout(): ControlLayout = ControlLayout(
            name = "Mojo-Style Default",
            buttons = listOf(
                ControlButtonSpec("esc", "ESC", 256, false, 0.04f, 0.06f, 54, 40),
                ControlButtonSpec("f3", "F3", 292, false, 0.14f, 0.06f, 48, 40),
                ControlButtonSpec("f5", "F5", 294, false, 0.23f, 0.06f, 48, 40),
                ControlButtonSpec("chat", "CHAT", 84, false, 0.72f, 0.06f, 60, 40),
                ControlButtonSpec("kbd", "KBD", -100, false, 0.85f, 0.06f, 56, 40),
                ControlButtonSpec("w", "W", 87, false, 0.12f, 0.56f, 52, 52),
                ControlButtonSpec("a", "A", 65, false, 0.04f, 0.72f, 52, 52),
                ControlButtonSpec("s", "S", 83, false, 0.12f, 0.72f, 52, 52),
                ControlButtonSpec("d", "D", 68, false, 0.20f, 0.72f, 52, 52),
                ControlButtonSpec("sneak", "SNEAK", 340, false, 0.42f, 0.76f, 84, 48),
                ControlButtonSpec("jump", "JUMP", 32, false, 0.54f, 0.76f, 84, 48),
                ControlButtonSpec("inv", "INV", 69, false, 0.76f, 0.56f, 52, 48),
                ControlButtonSpec("drop", "DROP", 81, false, 0.86f, 0.56f, 52, 48),
                ControlButtonSpec("pri", "PRI", 0, true, 0.75f, 0.72f, 64, 64),
                ControlButtonSpec("sec", "SEC", 1, true, 0.87f, 0.72f, 64, 64)
            )
        )
    }
}

class ControlLayoutStore(private val storage: StorageManager) {
    private val defaultFile: File get() = File(storage.controlLayoutsDir, "default_layout.json")

    fun loadLayout(): ControlLayout {
        if (!defaultFile.exists()) {
            val layout = ControlLayout.defaultLayout()
            saveLayout(layout)
            return layout
        }
        return try {
            ControlLayout.fromJson(JSONObject(defaultFile.readText()))
        } catch (_: Exception) {
            ControlLayout.defaultLayout()
        }
    }

    fun saveLayout(layout: ControlLayout) {
        defaultFile.parentFile?.mkdirs()
        defaultFile.writeText(layout.toJson().toString(2))
    }

    fun resetToDefault(): ControlLayout {
        val layout = ControlLayout.defaultLayout()
        saveLayout(layout)
        return layout
    }
}
