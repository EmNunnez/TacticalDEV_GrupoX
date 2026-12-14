package cl.duoc.tacticaldev.data.model

data class Usuario(
    val id: Long,
    val nombre: String,
    val email: String,
    val telefono: String?,
    val rol: Rol,
    val tipoOperario: TipoOperario?,
    val activo: Boolean
)

data class LoginRequest(val email: String, val password: String)

data class UsuarioRequest(
    val nombre: String,
    val email: String,
    val password: String?,
    val telefono: String?,
    val rol: Rol,
    val tipoOperario: TipoOperario?,
    val activo: Boolean? = true
)

/** Lo que se guarda en DataStore al iniciar sesión. */
data class Sesion(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val tipoOperario: TipoOperario?
)

/** Formato de error que devuelven los microservicios: {"mensaje": "..."} */
data class ErrorResponse(val mensaje: String?)

/** Recuperar contraseña: correo + teléfono registrados y la nueva contraseña. */
data class RecuperarPasswordRequest(val email: String, val telefono: String, val nuevaPassword: String)

/** Datos que el usuario puede cambiar de su propio perfil. */
data class PerfilRequest(val nombre: String, val telefono: String)

data class CambioPasswordRequest(val actual: String, val nueva: String)

/** Respuesta de confirmación del backend: {"mensaje": "..."} */
data class MensajeResponse(val mensaje: String?)
