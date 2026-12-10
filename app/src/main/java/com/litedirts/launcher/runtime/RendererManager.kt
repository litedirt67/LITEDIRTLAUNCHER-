package com.litedirts.launcher.runtime

import com.litedirts.launcher.core.model.RendererBackend

data class RendererConfig(
    val backend: RendererBackend,
    val jvmProperties: List<String>,
    val environmentVariables: Map<String, String>
)

class RendererManager {

    fun buildRendererConfig(
        backend: RendererBackend,
        resolutionScalePercent: Int,
        enableVsync: Boolean
    ): RendererConfig {
        val jvmProps = mutableListOf<String>()
        val env = mutableMapOf<String, String>()

        env["POJAV_RENDERER"] = backend.id
        env["LITEDIRT_RENDER_SCALE"] = resolutionScalePercent.toString()
        env["LIBGL_MIPMAP"] = "3"
        env["LIBGL_NORMALIZE"] = "1"
        env["LIBGL_VSYNC"] = if (enableVsync) "1" else "0"

        when (backend) {
            RendererBackend.GL4ES_114 -> {
                jvmProps.add("-Dorg.lwjgl.opengl.libname=libgl4es_114.so")
                env["LIBGL_ES"] = "2"
                env["LIBGL_GL"] = "21"
            }
            RendererBackend.GL4ES_115 -> {
                jvmProps.add("-Dorg.lwjgl.opengl.libname=libgl4es_115.so")
                jvmProps.add("-Dgl4es.coreprofile=true")
                env["LIBGL_ES"] = "3"
                env["LIBGL_GL"] = "32"
            }
            RendererBackend.ZINK_VULKAN -> {
                jvmProps.add("-Dorg.lwjgl.opengl.libname=libzink.so")
                env["MESA_GL_VERSION_OVERRIDE"] = "4.6"
                env["MESA_GLSL_VERSION_OVERRIDE"] = "460"
                env["GALLIUM_DRIVER"] = "zink"
            }
            RendererBackend.VIRGL -> {
                jvmProps.add("-Dorg.lwjgl.opengl.libname=libvirgl.so")
                env["GALLIUM_DRIVER"] = "virpipe"
            }
        }

        return RendererConfig(
            backend = backend,
            jvmProperties = jvmProps,
            environmentVariables = env
        )
    }
}
