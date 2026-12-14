package cl.duoc.tacticaldev.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Guarda la foto de perfil en el almacenamiento INTERNO de la app (filesDir).
 * Así sigue disponible aunque la foto original de la galería se borre.
 */
class AndroidAlmacenFotos(private val context: Context) : AlmacenFotos {

    override suspend fun guardarFotoPerfil(uri: String, usuarioId: Long): String? = withContext(Dispatchers.IO) {
        runCatching {
            val destino = File(context.filesDir, "perfil_$usuarioId.jpg")
            context.contentResolver.openInputStream(Uri.parse(uri))?.use { entrada ->
                destino.outputStream().use { salida -> entrada.copyTo(salida) }
            } ?: return@runCatching null
            destino.absolutePath
        }.getOrNull()
    }
}
