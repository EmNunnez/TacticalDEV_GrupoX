package cl.duoc.tacticaldev.repository

import cl.duoc.tacticaldev.data.local.SesionStore
import cl.duoc.tacticaldev.data.model.*
import cl.duoc.tacticaldev.data.remote.ApiUsuarios
import cl.duoc.tacticaldev.util.safeCall
import cl.duoc.tacticaldev.util.safeCallSinCuerpo
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val api: ApiUsuarios,
    private val sesionStore: SesionStore
) {
    val sesion: Flow<Sesion?> = sesionStore.sesion

    suspend fun login(email: String, password: String): Result<Usuario> =
        safeCall { api.login(LoginRequest(email.trim(), password)) }
            .onSuccess { sesionStore.guardar(it) }

    /** Auto-registro: siempre como CLIENTE. */
    suspend fun registrarCliente(nombre: String, email: String, telefono: String, password: String): Result<Usuario> =
        safeCall {
            api.registro(
                UsuarioRequest(
                    nombre = nombre.trim(),
                    email = email.trim(),
                    password = password,
                    telefono = telefono.trim().ifBlank { null },
                    rol = Rol.CLIENTE,
                    tipoOperario = null
                )
            )
        }

    suspend fun cerrarSesion() = sesionStore.cerrar()

    // ---------- Recuperación de contraseña ----------

    /** Devuelve el mensaje de confirmación del backend. */
    suspend fun recuperarPassword(email: String, telefono: String, nuevaPassword: String): Result<String> =
        safeCall { api.recuperar(RecuperarPasswordRequest(email.trim(), telefono.trim(), nuevaPassword)) }
            .map { it.mensaje ?: "Contraseña actualizada" }

    // ---------- Perfil ----------

    suspend fun obtenerPerfil(usuarioId: Long): Result<Usuario> = safeCall { api.obtener(usuarioId) }

    /** Actualiza el perfil en el backend y también la sesión local (para que el menú muestre el nuevo nombre). */
    suspend fun actualizarPerfil(usuarioId: Long, nombre: String, telefono: String): Result<Usuario> =
        safeCall { api.actualizarPerfil(usuarioId, PerfilRequest(nombre.trim(), telefono.trim())) }
            .onSuccess { sesionStore.guardar(it) }

    suspend fun cambiarPassword(usuarioId: Long, actual: String, nueva: String): Result<Unit> =
        safeCallSinCuerpo { api.cambiarPassword(usuarioId, CambioPasswordRequest(actual, nueva)) }

    fun fotoPerfil(usuarioId: Long): Flow<String?> = sesionStore.fotoPerfil(usuarioId)

    suspend fun guardarFotoPerfil(usuarioId: Long, ruta: String?) = sesionStore.guardarFotoPerfil(usuarioId, ruta)
}
