package cl.duoc.tacticaldev.domain

import cl.duoc.tacticaldev.data.model.Rol
import cl.duoc.tacticaldev.data.model.Sesion
import cl.duoc.tacticaldev.data.model.TipoOperario
import cl.duoc.tacticaldev.data.model.TipoSolicitud

/** Acciones que un usuario puede realizar en la app. */
enum class Permiso(val etiqueta: String) {
    CREAR_SOLICITUDES("Crear y cancelar solicitudes"),
    VER_MIS_EQUIPOS("Ver sus equipos y su historial"),
    REGISTRAR_VISITAS("Registrar visitas con foto + GPS"),
    ASIGNAR_SOLICITUDES("Asignar solicitudes a operarios"),
    VALIDAR_VISITAS("Aprobar o rechazar visitas"),
    PROGRAMAR_REVISIONES("Programar revisiones periódicas"),
    GESTIONAR_CATALOGO("Administrar puntos de venta y equipos"),
    GESTIONAR_USUARIOS("Administrar usuarios y roles"),
    EDITAR_PERFIL("Editar su perfil")
}

/**
 * Perfil de cada uno de los 4 roles (HERENCIA + POLIMORFISMO).
 *
 * La clase base define el comportamiento común y cada subclase sobrescribe
 * sus permisos, su título y si puede atender un tipo de solicitud.
 * La interfaz y los ViewModels trabajan con [PerfilRol] sin preguntar el tipo concreto.
 */
sealed class PerfilRol(val rol: Rol) {

    /** Permisos propios del rol (cada subclase los define). */
    protected abstract val permisosPropios: Set<Permiso>

    /** Título de la pantalla de inicio del rol. */
    abstract val titulo: String

    /** Todos los roles pueden editar su perfil (comportamiento heredado). */
    val permisos: Set<Permiso> get() = permisosPropios + Permiso.EDITAR_PERFIL

    fun puede(permiso: Permiso): Boolean = permiso in permisos

    /** Solo un operario atiende visitas en terreno: por defecto, ningún rol puede. */
    open fun puedeAtender(tipo: TipoSolicitud): Boolean = false

    open fun descripcion(): String = "${rol.etiqueta} · ${permisos.size} permisos"

    class Cliente : PerfilRol(Rol.CLIENTE) {
        override val permisosPropios = setOf(Permiso.CREAR_SOLICITUDES, Permiso.VER_MIS_EQUIPOS)
        override val titulo = "Mi minimarket"
    }

    class Operario(val tipo: TipoOperario?) : PerfilRol(Rol.OPERARIO) {
        override val permisosPropios = setOf(Permiso.REGISTRAR_VISITAS)
        override val titulo = tipo?.etiqueta ?: "Operario"

        /** Regla de negocio: qué solicitudes puede atender cada tipo de operario. */
        override fun puedeAtender(tipo: TipoSolicitud): Boolean = when (tipo) {
            TipoSolicitud.REPARACION -> this.tipo == TipoOperario.TECNICO
            TipoSolicitud.EQUIPO_NUEVO, TipoSolicitud.RETIRO ->
                this.tipo == TipoOperario.VENDEDOR || this.tipo == TipoOperario.TRANSPORTISTA
            TipoSolicitud.REVISION -> this.tipo != null
        }

        override fun descripcion(): String = "${rol.etiqueta} (${titulo}) · ${permisos.size} permisos"
    }

    class Supervisor : PerfilRol(Rol.SUPERVISOR) {
        override val permisosPropios = setOf(
            Permiso.ASIGNAR_SOLICITUDES, Permiso.VALIDAR_VISITAS, Permiso.PROGRAMAR_REVISIONES
        )
        override val titulo = "Panel supervisor"
    }

    class Administrador : PerfilRol(Rol.ADMINISTRADOR) {
        override val permisosPropios = setOf(Permiso.GESTIONAR_CATALOGO, Permiso.GESTIONAR_USUARIOS)
        override val titulo = "Administración"
    }

    companion object {
        fun de(rol: Rol, tipoOperario: TipoOperario? = null): PerfilRol = when (rol) {
            Rol.CLIENTE -> Cliente()
            Rol.OPERARIO -> Operario(tipoOperario)
            Rol.SUPERVISOR -> Supervisor()
            Rol.ADMINISTRADOR -> Administrador()
        }

        fun de(sesion: Sesion): PerfilRol = de(sesion.rol, sesion.tipoOperario)
    }
}
