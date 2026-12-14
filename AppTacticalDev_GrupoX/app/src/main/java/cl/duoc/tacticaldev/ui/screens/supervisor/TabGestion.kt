@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.duoc.tacticaldev.ui.screens.supervisor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.tacticaldev.data.model.Equipo
import cl.duoc.tacticaldev.domain.Permiso
import cl.duoc.tacticaldev.domain.PerfilRol
import cl.duoc.tacticaldev.ui.components.*
import cl.duoc.tacticaldev.ui.theme.AzulTactical
import cl.duoc.tacticaldev.viewmodel.GestionUiState

/**
 * Datos maestros: puntos de venta, equipos y usuarios.
 * Lo que se puede hacer depende del [PerfilRol] (polimorfismo):
 *  - Administrador: CRUD completo de locales, equipos y usuarios.
 *  - Supervisor: solo ve los equipos, su historial y programa revisiones.
 */
@Composable
fun TabGestion(
    subTab: Int,
    onSubTab: (Int) -> Unit,
    gestion: GestionUiState,
    onFormPunto: (Long?) -> Unit,
    onFormEquipo: (Long?) -> Unit,
    onFormUsuario: (Long?) -> Unit,
    onHistorial: (Long, String) -> Unit,
    onEliminarPunto: (Long) -> Unit,
    onEliminarEquipo: (Long) -> Unit,
    onEliminarUsuario: (Long) -> Unit,
    onProgramarRevision: (Equipo) -> Unit,
    idUsuarioActual: Long,
    perfil: PerfilRol
) {
    var confirmar by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val puedeEditar = perfil.puede(Permiso.GESTIONAR_CATALOGO)
    val puedeUsuarios = perfil.puede(Permiso.GESTIONAR_USUARIOS)
    val puedeProgramar = perfil.puede(Permiso.PROGRAMAR_REVISIONES)
    val titulos = buildList {
        if (puedeEditar) add(0 to "Puntos de venta")
        add(1 to "Equipos")
        if (puedeUsuarios) add(2 to "Usuarios")
    }
    // Si el rol no ve la pestaña elegida, se muestra Equipos
    val tabActual = if (titulos.any { it.first == subTab }) subTab else 1

    Column(Modifier.fillMaxSize()) {
        if (titulos.size > 1) {
            TabRow(selectedTabIndex = titulos.indexOfFirst { it.first == tabActual }) {
                titulos.forEach { (id, t) -> Tab(selected = tabActual == id, onClick = { onSubTab(id) }, text = { Text(t) }) }
            }
        }
        if (gestion.cargando && gestion.puntos.isEmpty()) { Cargando(); return@Column }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(320.dp),
            contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 88.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tabActual) {
                0 -> items(gestion.puntos, key = { "p${it.id}" }) { p ->
                    val cliente = gestion.clientes.firstOrNull { it.id == p.clienteId }?.nombre ?: "Cliente #${p.clienteId}"
                    FilaGestion(
                        titulo = p.nombre,
                        lineas = listOf("${p.direccion}, ${p.comuna}", "Cliente: $cliente",
                            "GPS: ${p.latitud}, ${p.longitud} · radio ${p.radioMetros} m"),
                        onEditar = { onFormPunto(p.id) },
                        onEliminar = { confirmar = "¿Eliminar el punto ${p.nombre}?" to { onEliminarPunto(p.id) } }
                    )
                }
                1 -> items(gestion.equipos, key = { "e${it.id}" }) { e ->
                    FilaGestion(
                        titulo = e.codigo,
                        chip = { EstadoChip(e.estado.etiqueta, colorEquipo(e.estado)) },
                        lineas = listOf("${e.tipo.etiqueta} · ${e.marca} ${e.modelo}", e.puntoVentaNombre ?: "En bodega"),
                        onEditar = if (puedeEditar) ({ onFormEquipo(e.id) }) else null,
                        onEliminar = if (puedeEditar) ({ confirmar = "¿Eliminar el equipo ${e.codigo}?" to { onEliminarEquipo(e.id) } }) else null,
                        extra = {
                            TextButton(onClick = { onHistorial(e.id, e.codigo) }) { Text("Historial") }
                            if (puedeProgramar && e.puntoVentaId != null) {
                                TextButton(onClick = { onProgramarRevision(e) }) { Text("Programar revisión") }
                            }
                        }
                    )
                }
                else -> items(gestion.usuarios, key = { "u${it.id}" }) { u ->
                    FilaGestion(
                        titulo = u.nombre,
                        chip = {
                            EstadoChip(u.tipoOperario?.etiqueta ?: u.rol.etiqueta,
                                if (u.activo) AzulTactical else MaterialTheme.colorScheme.outline)
                        },
                        lineas = listOfNotNull(u.email, u.telefono, if (!u.activo) "DESACTIVADO" else null),
                        onEditar = { onFormUsuario(u.id) },
                        onEliminar = if (u.id == idUsuarioActual) null
                        else ({ confirmar = "¿Eliminar a ${u.nombre}?" to { onEliminarUsuario(u.id) } })
                    )
                }
            }
        }
    }

    confirmar?.let { (texto, accion) ->
        ConfirmarDialog("Confirmar eliminación", texto, onConfirmar = { accion(); confirmar = null }, onCancelar = { confirmar = null })
    }
}

@Composable
private fun FilaGestion(
    titulo: String,
    lineas: List<String>,
    onEditar: (() -> Unit)?,
    onEliminar: (() -> Unit)?,
    chip: @Composable () -> Unit = {},
    extra: @Composable RowScope.() -> Unit = {}
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 14.dp, top = 12.dp, end = 6.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                chip()
                if (onEditar != null) IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, "Editar") }
                if (onEliminar != null) IconButton(onClick = onEliminar) { Icon(Icons.Filled.Delete, "Eliminar") }
            }
            lineas.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            Row(content = extra)
        }
    }
}
