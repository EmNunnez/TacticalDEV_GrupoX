package cl.duoc.tacticaldev.domain

import cl.duoc.tacticaldev.Fixtures
import cl.duoc.tacticaldev.data.model.Rol
import cl.duoc.tacticaldev.data.model.TipoOperario
import cl.duoc.tacticaldev.data.model.TipoSolicitud
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

/** Herencia y polimorfismo: cada rol tiene sus propios permisos y reglas. */
class PerfilRolTest : StringSpec({

    "se crea el perfil correcto para cada uno de los 4 roles" {
        PerfilRol.de(Rol.CLIENTE).shouldBeInstanceOf<PerfilRol.Cliente>()
        PerfilRol.de(Rol.OPERARIO, TipoOperario.TECNICO).shouldBeInstanceOf<PerfilRol.Operario>()
        PerfilRol.de(Rol.SUPERVISOR).shouldBeInstanceOf<PerfilRol.Supervisor>()
        PerfilRol.de(Rol.ADMINISTRADOR).shouldBeInstanceOf<PerfilRol.Administrador>()
        PerfilRol.de(Fixtures.sesion(rol = Rol.ADMINISTRADOR)).rol shouldBe Rol.ADMINISTRADOR
    }

    "cada rol tiene privilegios diferenciados" {
        val cliente = PerfilRol.de(Rol.CLIENTE)
        val operario = PerfilRol.de(Rol.OPERARIO, TipoOperario.VENDEDOR)
        val supervisor = PerfilRol.de(Rol.SUPERVISOR)
        val admin = PerfilRol.de(Rol.ADMINISTRADOR)

        cliente.puede(Permiso.CREAR_SOLICITUDES) shouldBe true
        cliente.puede(Permiso.VALIDAR_VISITAS) shouldBe false
        operario.puede(Permiso.REGISTRAR_VISITAS) shouldBe true
        operario.puede(Permiso.GESTIONAR_USUARIOS) shouldBe false
        supervisor.puede(Permiso.VALIDAR_VISITAS) shouldBe true
        supervisor.puede(Permiso.PROGRAMAR_REVISIONES) shouldBe true
        supervisor.puede(Permiso.GESTIONAR_CATALOGO) shouldBe false
        admin.puede(Permiso.GESTIONAR_USUARIOS) shouldBe true
        admin.puede(Permiso.GESTIONAR_CATALOGO) shouldBe true
        admin.puede(Permiso.ASIGNAR_SOLICITUDES) shouldBe false

        // Permiso heredado por todos los roles
        listOf(cliente, operario, supervisor, admin).forEach { it.puede(Permiso.EDITAR_PERFIL) shouldBe true }
    }

    "polimorfismo: solo el operario compatible puede atender cada solicitud" {
        val tecnico = PerfilRol.de(Rol.OPERARIO, TipoOperario.TECNICO)
        val vendedor = PerfilRol.de(Rol.OPERARIO, TipoOperario.VENDEDOR)
        val transportista = PerfilRol.de(Rol.OPERARIO, TipoOperario.TRANSPORTISTA)
        val sinTipo = PerfilRol.de(Rol.OPERARIO, null)

        tecnico.puedeAtender(TipoSolicitud.REPARACION) shouldBe true
        vendedor.puedeAtender(TipoSolicitud.REPARACION) shouldBe false
        vendedor.puedeAtender(TipoSolicitud.EQUIPO_NUEVO) shouldBe true
        transportista.puedeAtender(TipoSolicitud.RETIRO) shouldBe true
        tecnico.puedeAtender(TipoSolicitud.RETIRO) shouldBe false
        tecnico.puedeAtender(TipoSolicitud.REVISION) shouldBe true
        sinTipo.puedeAtender(TipoSolicitud.REVISION) shouldBe false

        // Los demás roles usan la implementación de la clase base
        PerfilRol.de(Rol.SUPERVISOR).puedeAtender(TipoSolicitud.REVISION) shouldBe false
        PerfilRol.de(Rol.CLIENTE).puedeAtender(TipoSolicitud.REPARACION) shouldBe false
    }

    "títulos y descripciones sobrescritos por cada rol" {
        PerfilRol.de(Rol.CLIENTE).titulo shouldBe "Mi minimarket"
        PerfilRol.de(Rol.SUPERVISOR).titulo shouldBe "Panel supervisor"
        PerfilRol.de(Rol.ADMINISTRADOR).titulo shouldBe "Administración"
        PerfilRol.de(Rol.OPERARIO, TipoOperario.TECNICO).titulo shouldBe "Técnico"
        PerfilRol.de(Rol.OPERARIO, null).titulo shouldBe "Operario"

        PerfilRol.de(Rol.ADMINISTRADOR).descripcion() shouldBe "Administrador · 3 permisos"
        PerfilRol.de(Rol.OPERARIO, TipoOperario.TECNICO).descripcion() shouldContain "(Técnico)"
        Permiso.entries.forEach { it.etiqueta.isNotBlank() shouldBe true }
    }
})
