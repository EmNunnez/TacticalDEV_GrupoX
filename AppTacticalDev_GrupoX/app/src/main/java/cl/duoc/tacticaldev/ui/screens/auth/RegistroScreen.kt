@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.duoc.tacticaldev.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import cl.duoc.tacticaldev.ui.components.BarraVolver
import cl.duoc.tacticaldev.ui.components.CampoValidado
import cl.duoc.tacticaldev.ui.components.MensajesSnackbar
import cl.duoc.tacticaldev.ui.tacticalViewModel
import cl.duoc.tacticaldev.viewmodel.RegistroViewModel

/** Registro de clientes. Al terminar inicia sesión y la navegación lo lleva a su inicio. */
@Composable
fun RegistroScreen(onVolver: () -> Unit) {
    val vm = tacticalViewModel { RegistroViewModel(it.authRepository) }
    val s by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    MensajesSnackbar(snackbar, s.error, null) {}

    Scaffold(
        topBar = { BarraVolver("Crear cuenta de cliente", onVolver) },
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
                    "Registra tu minimarket para solicitar equipos nuevos, reparaciones o retiros.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                CampoValidado("Nombre del local o responsable", s.nombre, vm::onNombre, s.errores.nombre,
                    Icons.Filled.Store, marcarValido = true)
                CampoValidado("Correo", s.email, vm::onEmail, s.errores.email, Icons.Filled.Email,
                    teclado = KeyboardType.Email, marcarValido = true)
                CampoValidado("Teléfono", s.telefono, vm::onTelefono, s.errores.telefono, Icons.Filled.Phone,
                    teclado = KeyboardType.Phone, ayuda = "Se usa para recuperar tu contraseña", marcarValido = true)
                CampoValidado("Contraseña", s.password, vm::onPassword, s.errores.password, Icons.Filled.Lock,
                    teclado = KeyboardType.Password, esPassword = true, ayuda = "Mínimo 8 caracteres, con letras y números")
                CampoValidado("Confirmar contraseña", s.confirmar, vm::onConfirmar, s.errores.confirmar, Icons.Filled.LockReset,
                    teclado = KeyboardType.Password, esPassword = true)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = s.aceptaTerminos, onCheckedChange = vm::onTerminos)
                    Text("Acepto el uso de cámara y ubicación para verificar las visitas", style = MaterialTheme.typography.bodySmall)
                }
                s.errores.terminos?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                Spacer(Modifier.height(12.dp))
                Button(onClick = vm::registrar, enabled = !s.cargando, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    if (s.cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text("Crear cuenta")
                }
                Text(
                    "Los operarios y supervisores son creados por TacticalDEV.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
