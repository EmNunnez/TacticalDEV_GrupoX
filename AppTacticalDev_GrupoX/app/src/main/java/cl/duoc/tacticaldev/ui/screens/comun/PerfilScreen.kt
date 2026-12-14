@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.duoc.tacticaldev.ui.screens.comun

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.tacticaldev.ui.components.*
import cl.duoc.tacticaldev.ui.tacticalViewModel
import cl.duoc.tacticaldev.util.ImageUtils
import cl.duoc.tacticaldev.viewmodel.PerfilViewModel
import coil.compose.AsyncImage
import java.io.File

/**
 * Mi perfil (todos los roles).
 *  - Nombre y teléfono se guardan en el backend (almacenamiento externo).
 *  - La foto de perfil se guarda solo en el teléfono (almacenamiento local).
 */
@Composable
fun PerfilScreen(usuarioId: Long, onVolver: () -> Unit) {
    val vm = tacticalViewModel(key = "perfil-$usuarioId") { PerfilViewModel(it.authRepository, it.almacenFotos, usuarioId) }
    val s by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    MensajesSnackbar(snackbar, s.error, s.mensaje, vm::limpiarMensajes)

    // ---- Recursos nativos: cámara y galería para la foto de perfil ----
    var uriCamara by rememberSaveable { mutableStateOf<String?>(null) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) vm.onFotoSeleccionada(uri.toString())
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = uriCamara
        if (ok && u != null) vm.onFotoSeleccionada(u)
    }
    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            val u = ImageUtils.crearUriTemporal(context)
            uriCamara = u.toString()
            camara.launch(u)
        }
    }

    Scaffold(topBar = { BarraVolver("Mi perfil", onVolver) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        if (s.cargando && s.usuario == null) {
            Box(Modifier.padding(padding)) { Cargando() }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // ---------- Foto (local) ----------
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        val foto = s.foto
                        if (foto != null) {
                            AsyncImage(
                                model = File(foto),
                                contentDescription = "Foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Filled.Person, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { permisoCamara.launch(Manifest.permission.CAMERA) }) {
                            Icon(Icons.Filled.PhotoCamera, null); Spacer(Modifier.width(4.dp)); Text("Cámara")
                        }
                        OutlinedButton(onClick = { galeria.launch("image/*") }) {
                            Icon(Icons.Filled.PhotoLibrary, null); Spacer(Modifier.width(4.dp)); Text("Galería")
                        }
                        if (s.foto != null) {
                            IconButton(onClick = vm::quitarFoto) { Icon(Icons.Filled.Delete, "Quitar foto") }
                        }
                    }
                    Text("La foto se guarda solo en este teléfono", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }

                // ---------- Rol y permisos (polimorfismo) ----------
                s.perfil?.let { perfil ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(perfil.descripcion(), fontWeight = FontWeight.Bold)
                            Text(s.usuario?.email.orEmpty(), style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            perfil.permisos.forEach { p ->
                                Text("• ${p.etiqueta}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // ---------- Datos (backend) ----------
                Text("Mis datos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                CampoValidado("Nombre", s.nombre, vm::onNombre, s.errores.nombre, Icons.Filled.Badge, marcarValido = true)
                CampoValidado("Teléfono", s.telefono, vm::onTelefono, s.errores.telefono, Icons.Filled.Phone,
                    teclado = KeyboardType.Phone, marcarValido = true)
                Button(
                    onClick = vm::guardarDatos,
                    enabled = !s.guardando && s.hayCambios,
                    modifier = Modifier.fillMaxWidth().animateContentSize()
                ) {
                    if (s.guardando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(if (s.hayCambios) "Guardar cambios" else "Sin cambios")
                }

                // ---------- Contraseña (backend) ----------
                Text("Cambiar contraseña", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                CampoValidado("Contraseña actual", s.actual, vm::onActual, s.errores.actual, Icons.Filled.Lock,
                    teclado = KeyboardType.Password, esPassword = true)
                CampoValidado("Nueva contraseña", s.nueva, vm::onNueva, s.errores.nueva, Icons.Filled.LockReset,
                    teclado = KeyboardType.Password, esPassword = true, ayuda = "Mínimo 8 caracteres, con letras y números")
                CampoValidado("Confirmar nueva contraseña", s.confirmar, vm::onConfirmar, s.errores.confirmar,
                    Icons.Filled.LockReset, teclado = KeyboardType.Password, esPassword = true)
                OutlinedButton(onClick = vm::cambiarPassword, enabled = !s.guardando, modifier = Modifier.fillMaxWidth()) {
                    Text("Actualizar contraseña")
                }
            }
        }
    }
}
