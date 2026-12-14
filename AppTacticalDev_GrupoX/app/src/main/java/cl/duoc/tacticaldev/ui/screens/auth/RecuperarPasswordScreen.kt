@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.duoc.tacticaldev.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.tacticaldev.ui.components.BarraVolver
import cl.duoc.tacticaldev.ui.components.CampoValidado
import cl.duoc.tacticaldev.ui.components.MensajesSnackbar
import cl.duoc.tacticaldev.ui.tacticalViewModel
import cl.duoc.tacticaldev.ui.theme.VerdeOk
import cl.duoc.tacticaldev.viewmodel.RecuperarPasswordViewModel

/** Recuperación de contraseña: correo + teléfono registrados y nueva contraseña. */
@Composable
fun RecuperarPasswordScreen(onVolver: () -> Unit) {
    val vm = tacticalViewModel { RecuperarPasswordViewModel(it.authRepository) }
    val s by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    MensajesSnackbar(snackbar, s.error, null) {}

    Scaffold(
        topBar = { BarraVolver("Recuperar contraseña", onVolver) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Para verificar que la cuenta es tuya, ingresa el correo y el teléfono con que te registraste.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                CampoValidado("Correo", s.email, vm::onEmail, s.errores.email, Icons.Filled.Email,
                    teclado = KeyboardType.Email)
                CampoValidado("Teléfono registrado", s.telefono, vm::onTelefono, s.errores.telefono, Icons.Filled.Phone,
                    teclado = KeyboardType.Phone)
                CampoValidado("Nueva contraseña", s.nueva, vm::onNueva, s.errores.nueva, Icons.Filled.Lock,
                    teclado = KeyboardType.Password, esPassword = true, ayuda = "Mínimo 8 caracteres, con letras y números")
                CampoValidado("Confirmar nueva contraseña", s.confirmar, vm::onConfirmar, s.errores.confirmar,
                    Icons.Filled.LockReset, teclado = KeyboardType.Password, esPassword = true)

                Spacer(Modifier.height(12.dp))
                Button(onClick = vm::enviar, enabled = !s.enviando, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    if (s.enviando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text("Cambiar contraseña")
                }

                // Confirmación animada al terminar
                AnimatedVisibility(visible = s.exito != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VerdeOk.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    ) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.CheckCircle, null, Modifier.size(40.dp), tint = VerdeOk)
                            Text(s.exito.orEmpty(), fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onVolver) { Text("Ir a iniciar sesión") }
                        }
                    }
                }
            }
        }
    }
}
