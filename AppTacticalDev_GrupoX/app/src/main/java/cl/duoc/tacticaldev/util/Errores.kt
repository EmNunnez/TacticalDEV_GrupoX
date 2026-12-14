package cl.duoc.tacticaldev.util

/**
 * Jerarquía de excepciones de la app (HERENCIA + POLIMORFISMO).
 *
 * Todas heredan de [AppException] y cada una sobrescribe [reintentable] y [titulo].
 * Así el código que las recibe no necesita saber el tipo concreto:
 * por ejemplo, VisitaRepository guarda la visita en el teléfono solo si el error es reintentable.
 */
sealed class AppException(mensaje: String) : Exception(mensaje) {
    /** true si tiene sentido volver a intentar la operación más tarde. */
    abstract val reintentable: Boolean

    /** Título corto para mostrar al usuario. */
    abstract val titulo: String

    /** Texto completo que ve el usuario en la interfaz. */
    open fun mensajeUsuario(): String = "$titulo: $message"
}

/** Error de negocio devuelto por el backend (400, 404, 409...). Reintentar no lo soluciona. */
class ApiException(mensaje: String, val codigo: Int) : AppException(mensaje) {
    override val reintentable = false
    override val titulo = when (codigo) {
        400 -> "Datos inválidos"
        401, 403 -> "Acceso denegado"
        404 -> "No encontrado"
        409 -> "Conflicto"
        in 500..599 -> "Error del servidor"
        else -> "Error"
    }
}

/** No se pudo contactar al servidor (sin internet, EC2 apagada, timeout). Se puede reintentar. */
class SinConexionException : AppException("Sin conexión con el servidor. Verifique su red") {
    override val reintentable = true
    override val titulo = "Sin conexión"
    override fun mensajeUsuario(): String = message ?: titulo
}

/** Cualquier otro error inesperado. */
class ErrorInesperadoException(mensaje: String) : AppException(mensaje) {
    override val reintentable = false
    override val titulo = "Error inesperado"
}
