package cl.duoc.tacticaldev.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tacticaldev.data.model.Usuario
import cl.duoc.tacticaldev.domain.PerfilRol
import cl.duoc.tacticaldev.repository.AuthRepository
import cl.duoc.tacticaldev.util.AlmacenFotos
import cl.duoc.tacticaldev.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilErrores(
    val nombre: String? = null,
    val telefono: String? = null,
    val actual: String? = null,
    val nueva: String? = null,
    val confirmar: String? = null
)

data class PerfilUiState(
    val cargando: Boolean = true,
    val usuario: Usuario? = null,
    val nombre: String = "",
    val telefono: String = "",
    val actual: String = "",
    val nueva: String = "",
    val confirmar: String = "",
    /** Ruta de la foto guardada en el teléfono (DataStore + almacenamiento interno). */
    val foto: String? = null,
    val errores: PerfilErrores = PerfilErrores(),
    val guardando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
) {
    /** Perfil del rol (polimorfismo): permisos y título según el rol del usuario. */
    val perfil: PerfilRol? get() = usuario?.let { PerfilRol.de(it.rol, it.tipoOperario) }

    val hayCambios get() = usuario != null && (nombre.trim() != usuario.nombre || telefono.trim() != usuario.telefono.orEmpty())
}

/**
 * Mi perfil (todos los roles):
 *  - datos del perfil -> backend (almacenamiento EXTERNO, MariaDB en AWS)
 *  - foto de perfil   -> solo en el teléfono (almacenamiento LOCAL, DataStore)
 */
class PerfilViewModel(
    private val auth: AuthRepository,
    private val almacen: AlmacenFotos,
    private val usuarioId: Long
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            auth.fotoPerfil(usuarioId).collect { ruta -> _estado.update { it.copy(foto = ruta) } }
        }
        cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            auth.obtenerPerfil(usuarioId)
                .onSuccess { u -> _estado.update { it.conUsuario(u).copy(cargando = false) } }
                .onFailure { e -> _estado.update { it.copy(cargando = false, error = e.message) } }
        }
    }

    fun onNombre(v: String) = _estado.update { it.copy(nombre = v, errores = it.errores.copy(nombre = null)) }
    fun onTelefono(v: String) = _estado.update { it.copy(telefono = v, errores = it.errores.copy(telefono = null)) }
    fun onActual(v: String) = _estado.update { it.copy(actual = v, errores = it.errores.copy(actual = null)) }
    fun onNueva(v: String) = _estado.update { it.copy(nueva = v, errores = it.errores.copy(nueva = null)) }
    fun onConfirmar(v: String) = _estado.update { it.copy(confirmar = v, errores = it.errores.copy(confirmar = null)) }

    // ---------- Datos (backend) ----------

    fun validarDatos(): Boolean {
        val s = _estado.value
        val e = s.errores.copy(nombre = Validaciones.nombre(s.nombre), telefono = Validaciones.telefonoObligatorio(s.telefono))
        _estado.update { it.copy(errores = e) }
        return e.nombre == null && e.telefono == null
    }

    fun guardarDatos() {
        if (_estado.value.guardando || !validarDatos()) return
        val s = _estado.value
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            auth.actualizarPerfil(usuarioId, s.nombre, s.telefono)
                .onSuccess { u -> _estado.update { it.conUsuario(u).copy(guardando = false, mensaje = "Perfil actualizado") } }
                .onFailure { e -> _estado.update { it.copy(guardando = false, error = e.message) } }
        }
    }

    // ---------- Contraseña (backend) ----------

    fun validarPassword(): Boolean {
        val s = _estado.value
        val e = s.errores.copy(
            actual = if (s.actual.isBlank()) "Ingrese su contraseña actual" else null,
            nueva = Validaciones.password(s.nueva) ?: if (s.nueva == s.actual) "Debe ser distinta a la actual" else null,
            confirmar = Validaciones.confirmarPassword(s.nueva, s.confirmar)
        )
        _estado.update { it.copy(errores = e) }
        return e.actual == null && e.nueva == null && e.confirmar == null
    }

    fun cambiarPassword() {
        if (_estado.value.guardando || !validarPassword()) return
        val s = _estado.value
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            auth.cambiarPassword(usuarioId, s.actual, s.nueva)
                .onSuccess {
                    _estado.update { it.copy(guardando = false, actual = "", nueva = "", confirmar = "", mensaje = "Contraseña actualizada") }
                }
                .onFailure { e -> _estado.update { it.copy(guardando = false, error = e.message) } }
        }
    }

    // ---------- Foto (local) ----------

    fun onFotoSeleccionada(uri: String) {
        viewModelScope.launch {
            val ruta = almacen.guardarFotoPerfil(uri, usuarioId)
            if (ruta == null) {
                _estado.update { it.copy(error = "No se pudo guardar la foto") }
            } else {
                auth.guardarFotoPerfil(usuarioId, ruta)
                _estado.update { it.copy(mensaje = "Foto guardada en el teléfono") }
            }
        }
    }

    fun quitarFoto() {
        viewModelScope.launch { auth.guardarFotoPerfil(usuarioId, null) }
    }

    fun limpiarMensajes() = _estado.update { it.copy(error = null, mensaje = null) }

    private fun PerfilUiState.conUsuario(u: Usuario) = copy(
        usuario = u,
        nombre = u.nombre,
        telefono = u.telefono.orEmpty()
    )
}
