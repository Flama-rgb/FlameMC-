package com.flamemc.app

import android.content.Context
import android.net.Uri
import java.io.File

internal fun copyModelFile(context: Context, uri: Uri, role: String): File {
    val names = mapOf(
        "model" to "video-model.gguf",
        "vae" to "video-vae.safetensors",
        "t5" to "video-t5.gguf"
    )
    val target = File(File(context.filesDir, "models"), names[role] ?: error("Unknown model file type"))
    target.parentFile?.mkdirs()
    val input = context.contentResolver.openInputStream(uri) ?: error("Could not open the selected file")
    input.use { source -> target.outputStream().use { destination -> source.copyTo(destination) } }
    require(target.length() > 0L) { "The selected file is empty." }
    return target
}
