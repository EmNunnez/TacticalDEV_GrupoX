@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.duoc.tacticaldev.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.tacticaldev.data.model.Rol
import cl.duoc.tacticaldev.data.model.Sesion
import cl.duoc.tacticaldev.domain.PerfilRol
import cl.duoc.tacticaldev.ui.components.AppScaffold
import cl.duoc.tacticaldev.ui.components.Indicador
import cl.duoc.tacticaldev.ui.components.MensajesSnackbar
import cl.duoc.tacticaldev.ui.screens.supervisor.TabGestion
import cl.duoc.tacticaldev.ui.tacticalViewModel
import cl.duoc.tacticaldev.ui.theme.AzulTactical
import cl.duoc.tacticaldev.ui.theme.RojoAlerta
import cl.duoc.tacticaldev.ui.theme.VerdeOk
import cl.duoc.tacticaldev.viewmodel.GestionViewModel

/** Inicio del ADMINISTRADOR: CRUD de puntos de venta, equipos y usuarios (4 roles). */
@Composable
fun AdminHomeScreen(
    sesion: Sesion,
    recargar: Boolean,
    onRecargado: () -> Unit,
    onFormPunto: (Long?) -> Unit,
    onFormEquipo: (Long?) -> Unit,
    onFormUsuario: (Long?) -> Unit,
    onHistorial: (Long, String) -> Unit,
    onPerfil: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val vm = tacticalViewModel(key = "admin") {
        GestionViewModel(it.catalogoRepository, it.usuarioRepository, it.solicitudRepository, it.locationProvider)
    }
    val g by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    val perfil = PerfilRol.de(sesion)

    LaunchedEffect(recargar) { if (recargar) { vm.cargar(); onRecargado() } }
    MensajesSnackbar(snackbar, g.error, g.mensaje, vm::limpiarMensajes)

    AppScaffold(
        titulo = perfil.titulo,
        sesion = sesion,
        onCerrarSesion = onCerrarSesion,
        snackbarHost = snackbar,
        onPerfil = onPerfil,
        acciones = { IconButton(onClick = vm::cargar) { Icon(Icons.Filled.Refresh, "Actualizar") } },
        fab = {
            FloatingActionButton(onClick = {
                when (subTab) { 0 -> onFormPunto(null); 1 -> onFormEquipo(null); else -> onFormUsuario(null) }
            }) { Icon(Icons.Filled.Add, "Agregar") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Resumen de los datos maestros
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Indicador(g.puntos.size, "Locales", AzulTactical, Modifier.weight(1f))
                Indicador(g.equipos.size, "Equipos", VerdeOk, Modifier.weight(1f))
                Indicador(g.equiposConFalla, "Con falla", RojoAlerta, Modifier.weight(1f))
                Indicador(g.usuarios.count { it.rol == Rol.OPERARIO }, "Operarios", AzulTactical, Modifier.weight(1f))
            }
            TabGestion(
                subTab = subTab, onSubTab = { subTab = it },
                gestion = g,
                onFormPunto = onFormPunto, onFormEquipo = onFormEquipo, onFormUsuario = onFormUsuario,
                onHistorial = onHistorial,
                onEliminarPunto = vm::eliminarPunto,
                onEliminarEquipo = vm::eliminarEquipo,
                onEliminarUsuario = vm::eliminarUsuario,
                onProgramarRevision = vm::programarRevision,
                idUsuarioActual = sesion.id,
                perfil = perfil
            )
        }
    }
}
