package cl.duoc.tacticaldev.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tacticaldev.repository.AuthRepository
import cl.duoc.tacticaldev.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecuperarErrores(
    val email: String? = null,
    val telefono: String? = null,
    val nueva: String? = null,
    val confirmar: String? = null
) {
    val hayErrores get() = listOf(email, telefono, nueva, confirmar).any { it != null }
}

data class RecuperarUiState(
    val email: String = "",
    val telefono: String = "",
    val nueva: String = "",
    val confirmar: String = "",
    val errores: RecuperarErrores = RecuperarErrores(),
    val enviando: Boolean = false,
    /** Mensaje de éxito del backend: cuando no es null se vuelve al login. */
    val exito: String? = null,
    val error: String? = null
)

/** Recuperación de contraseña verificando correo + teléfono registrados. */
class RecuperarPasswordViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun onEmail(v: String) = _estado.update { it.copy(email = v, errores = it.errores.copy(email = null), error = null) }
    fun onTelefono(v: String) = _estado.update { it.copy(telefono = v, errores = it.errores.copy(telefono = null), error = null) }
    fun onNueva(v: String) = _estado.update { it.copy(nueva = v, errores = it.errores.copy(nueva = null)) }
    fun onConfirmar(v: String) = _estado.update { it.copy(confirmar = v, errores = it.errores.copy(confirmar = null)) }

    fun validarFormulario(): Boolean {
        val s = _estado.value
        val errores = RecuperarErrores(
            email = Validaciones.email(s.email),
            telefono = Validaciones.telefonoObligatorio(s.telefono),
            nueva = Validaciones.password(s.nueva),
            confirmar = Validaciones.confirmarPassword(s.nueva, s.confirmar)
        )
        _estado.update { it.copy(errores = errores) }
        return !errores.hayErrores
    }

    fun enviar() {
        if (_estado.value.enviando || !validarFormulario()) return
        val s = _estado.value
        _estado.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            auth.recuperarPassword(s.email, s.telefono, s.nueva)
                .onSuccess { msg -> _estado.update { it.copy(enviando = false, exito = msg) } }
                .onFailure { e -> _estado.update { it.copy(enviando = false, error = e.message) } }
        }
    }
}
