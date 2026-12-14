package cl.duoc.tacticaldev

import cl.duoc.tacticaldev.data.local.SesionStore
import cl.duoc.tacticaldev.data.model.*
import cl.duoc.tacticaldev.data.remote.ApiUsuarios
import cl.duoc.tacticaldev.repository.AuthRepository
import cl.duoc.tacticaldev.util.*
import cl.duoc.tacticaldev.viewmodel.PerfilViewModel
import cl.duoc.tacticaldev.viewmodel.RecuperarPasswordViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import retrofit2.Response
import java.io.IOException

// ======================= Jerarquía de excepciones =======================

class ErroresTest : StringSpec({

    "cada excepción define si se puede reintentar (polimorfismo)" {
        val errores: List<AppException> = listOf(
            ApiException("Datos malos", 400), SinConexionException(), ErrorInesperadoException("raro")
        )
        errores.map { it.reintentable } shouldBe listOf(false, true, false)
        errores.forEach { it.mensajeUsuario().isNotBlank() shouldBe true }
    }

    "títulos según el código HTTP del backend" {
        ApiException("x", 400).titulo shouldBe "Datos inválidos"
        ApiException("x", 401).titulo shouldBe "Acceso denegado"
        ApiException("x", 403).titulo shouldBe "Acceso denegado"
        ApiException("x", 404).titulo shouldBe "No encontrado"
        ApiException("x", 409).titulo shouldBe "Conflicto"
        ApiException("x", 503).titulo shouldBe "Error del servidor"
        ApiException("x", 418).titulo shouldBe "Error"
        ApiException("Ya existe", 409).mensajeUsuario() shouldBe "Conflicto: Ya existe"
        SinConexionException().mensajeUsuario() shouldContain "Sin conexión"
        ErrorInesperadoException("raro").titulo shouldBe "Error inesperado"
    }

    "safeCall respeta las AppException que ya vienen tipadas" {
        val propia = ApiException("regla de negocio", 409)
        safeCall<Int> { throw propia }.exceptionOrNull() shouldBe propia
        safeCall<Int> { throw IOException() }.exceptionOrNull().shouldBeInstanceOf<SinConexionException>()
        safeCall<Int> { throw IllegalStateException() }.exceptionOrNull()?.message shouldBe "Error inesperado"
    }

    "teléfono obligatorio para recuperar la contraseña" {
        Validaciones.telefonoObligatorio("") shouldBe "El teléfono es obligatorio"
        Validaciones.telefonoObligatorio("12").shouldNotBeNull()
        Validaciones.telefonoObligatorio("+56912345678").shouldBeNull()
    }
})

// ======================= Repositorio: recuperar contraseña y perfil =======================

class AuthPerfilRepositoryTest : StringSpec({
    val api = mockk<ApiUsuarios>()
    val store = mockk<SesionStore>(relaxed = true)
    every { store.sesion } returns flowOf(null)
    val repo = AuthRepository(api, store)

    "recuperar contraseña envía correo, teléfono y nueva clave" {
        val slot = slot<RecuperarPasswordRequest>()
        coEvery { api.recuperar(capture(slot)) } returns MensajeResponse("Contraseña actualizada. Ya puede iniciar sesión")
        repo.recuperarPassword(" a@b.cl ", " +56912345678 ", "Nueva1234").getOrThrow() shouldContain "actualizada"
        slot.captured shouldBe RecuperarPasswordRequest("a@b.cl", "+56912345678", "Nueva1234")
        coEvery { api.recuperar(any()) } returns MensajeResponse(null)
        repo.recuperarPassword("a@b.cl", "1", "x").getOrThrow() shouldBe "Contraseña actualizada"
    }

    "error al recuperar: teléfono distinto" {
        coEvery { api.recuperar(any()) } throws Fixtures.httpError(400, "El teléfono no coincide con el registrado en la cuenta")
        repo.recuperarPassword("a@b.cl", "999", "Nueva1234").exceptionOrNull()?.message shouldBe
                "El teléfono no coincide con el registrado en la cuenta"
    }

    "actualizar perfil guarda también la sesión local" {
        val u = Fixtures.usuario(7, Rol.CLIENTE).copy(nombre = "Pepe Nuevo", telefono = "+56911112222")
        coEvery { api.actualizarPerfil(7, PerfilRequest("Pepe Nuevo", "+56911112222")) } returns u
        repo.actualizarPerfil(7, " Pepe Nuevo ", " +56911112222 ").getOrThrow() shouldBe u
        coVerify { store.guardar(u) }
        coEvery { api.obtener(7) } returns u
        repo.obtenerPerfil(7).getOrThrow().nombre shouldBe "Pepe Nuevo"
    }

    "cambiar contraseña y foto de perfil local" {
        coEvery { api.cambiarPassword(7, CambioPasswordRequest("Vieja1234", "Nueva1234")) } returns Response.success(Unit)
        repo.cambiarPassword(7, "Vieja1234", "Nueva1234").isSuccess shouldBe true
        every { store.fotoPerfil(7) } returns flowOf("/data/perfil_7.jpg")
        repo.fotoPerfil(7).first() shouldBe "/data/perfil_7.jpg"
        repo.guardarFotoPerfil(7, "/data/perfil_7.jpg")
        coVerify { store.guardarFotoPerfil(7, "/data/perfil_7.jpg") }
    }
})

// ======================= ViewModel: recuperar contraseña =======================

class RecuperarPasswordViewModelTest : ViewModelSpec({
    fun llenar(vm: RecuperarPasswordViewModel) {
        vm.onEmail("cliente@minimarket.cl")
        vm.onTelefono("+56900000000")
        vm.onNueva("Nueva1234")
        vm.onConfirmar("Nueva1234")
    }

    "formulario vacío muestra error en cada campo" {
        val vm = RecuperarPasswordViewModel(mockk())
        vm.validarFormulario() shouldBe false
        with(vm.estado.value.errores) {
            email.shouldNotBeNull(); telefono.shouldNotBeNull(); nueva.shouldNotBeNull(); confirmar.shouldNotBeNull()
            hayErrores shouldBe true
        }
        vm.onEmail("x"); vm.onTelefono("x"); vm.onNueva("x"); vm.onConfirmar("x")
        vm.estado.value.errores.hayErrores shouldBe false
    }

    "recuperación exitosa" {
        val auth = mockk<AuthRepository>()
        coEvery { auth.recuperarPassword("cliente@minimarket.cl", "+56900000000", "Nueva1234") } returns
                Result.success("Contraseña actualizada. Ya puede iniciar sesión")
        val vm = RecuperarPasswordViewModel(auth)
        llenar(vm)
        vm.enviar()
        vm.estado.value.exito shouldBe "Contraseña actualizada. Ya puede iniciar sesión"
        vm.estado.value.enviando shouldBe false
    }

    "teléfono que no coincide muestra el error del backend" {
        val auth = mockk<AuthRepository>()
        coEvery { auth.recuperarPassword(any(), any(), any()) } returns Result.failure(Exception("El teléfono no coincide"))
        val vm = RecuperarPasswordViewModel(auth)
        llenar(vm)
        vm.enviar()
        vm.estado.value.error shouldBe "El teléfono no coincide"
        vm.estado.value.exito.shouldBeNull()
    }

    "contraseñas distintas no se envían" {
        val auth = mockk<AuthRepository>()
        val vm = RecuperarPasswordViewModel(auth)
        llenar(vm)
        vm.onConfirmar("Otra1234")
        vm.enviar()
        vm.estado.value.errores.confirmar shouldBe "Las contraseñas no coinciden"
        coVerify(exactly = 0) { auth.recuperarPassword(any(), any(), any()) }
    }
})

// ======================= ViewModel: mi perfil =======================

class PerfilViewModelTest : ViewModelSpec({
    val usuario = Fixtures.usuario(7, Rol.CLIENTE).copy(nombre = "Don Pepe", telefono = "+56911112222")

    fun crear(
        auth: AuthRepository = mockk(),
        almacen: AlmacenFotos = mockk(),
        foto: MutableStateFlow<String?> = MutableStateFlow(null)
    ): Triple<PerfilViewModel, AuthRepository, AlmacenFotos> {
        every { auth.fotoPerfil(7) } returns foto
        coEvery { auth.obtenerPerfil(7) } returns Result.success(usuario)
        return Triple(PerfilViewModel(auth, almacen, 7), auth, almacen)
    }

    "carga los datos del perfil y el rol (polimorfismo)" {
        val (vm) = crear()
        with(vm.estado.value) {
            cargando shouldBe false
            nombre shouldBe "Don Pepe"
            telefono shouldBe "+56911112222"
            perfil.shouldNotBeNull().titulo shouldBe "Mi minimarket"
            hayCambios shouldBe false
            foto.shouldBeNull()
        }
    }

    "error al cargar el perfil" {
        val auth = mockk<AuthRepository>()
        every { auth.fotoPerfil(7) } returns flowOf(null)
        coEvery { auth.obtenerPerfil(7) } returns Result.failure(Exception("Sin conexión"))
        val vm = PerfilViewModel(auth, mockk(), 7)
        vm.estado.value.error shouldBe "Sin conexión"
        vm.estado.value.perfil.shouldBeNull()
        vm.estado.value.hayCambios shouldBe false
    }

    "editar y guardar datos (backend)" {
        val (vm, auth) = crear()
        vm.onNombre("")
        vm.onTelefono("12")
        vm.guardarDatos()
        vm.estado.value.errores.nombre.shouldNotBeNull()
        vm.estado.value.errores.telefono.shouldNotBeNull()

        val actualizado = usuario.copy(nombre = "Pepe Nuevo")
        coEvery { auth.actualizarPerfil(7, "Pepe Nuevo", "+56911112222") } returns Result.success(actualizado)
        vm.onNombre("Pepe Nuevo")
        vm.onTelefono("+56911112222")
        vm.estado.value.hayCambios shouldBe true
        vm.guardarDatos()
        vm.estado.value.mensaje shouldBe "Perfil actualizado"
        vm.estado.value.hayCambios shouldBe false

        coEvery { auth.actualizarPerfil(any(), any(), any()) } returns Result.failure(Exception("Error del servidor (500)"))
        vm.onNombre("Otro Nombre")
        vm.guardarDatos()
        vm.estado.value.error shouldBe "Error del servidor (500)"
        vm.limpiarMensajes()
        vm.estado.value.error.shouldBeNull()
        vm.estado.value.mensaje.shouldBeNull()
    }

    "cambiar contraseña valida la actual, la nueva y la confirmación" {
        val (vm, auth) = crear()
        vm.cambiarPassword()
        with(vm.estado.value.errores) { actual.shouldNotBeNull(); nueva.shouldNotBeNull(); confirmar.shouldNotBeNull() }

        vm.onActual("Clave1234"); vm.onNueva("Clave1234"); vm.onConfirmar("Clave1234")
        vm.validarPassword() shouldBe false
        vm.estado.value.errores.nueva shouldBe "Debe ser distinta a la actual"

        coEvery { auth.cambiarPassword(7, "Clave1234", "Nueva1234") } returns Result.success(Unit)
        vm.onNueva("Nueva1234"); vm.onConfirmar("Nueva1234")
        vm.cambiarPassword()
        vm.estado.value.mensaje shouldBe "Contraseña actualizada"
        vm.estado.value.actual shouldBe ""

        coEvery { auth.cambiarPassword(any(), any(), any()) } returns Result.failure(Exception("La contraseña actual es incorrecta"))
        vm.onActual("Mala1234"); vm.onNueva("Nueva5678"); vm.onConfirmar("Nueva5678")
        vm.cambiarPassword()
        vm.estado.value.error shouldBe "La contraseña actual es incorrecta"
    }

    "foto de perfil se guarda solo en el teléfono (almacenamiento local)" {
        val foto = MutableStateFlow<String?>(null)
        val (vm, auth, almacen) = crear(mockk(relaxed = true), mockk(), foto)
        coEvery { almacen.guardarFotoPerfil("content://foto", 7) } returns "/files/perfil_7.jpg"
        vm.onFotoSeleccionada("content://foto")
        coVerify { auth.guardarFotoPerfil(7, "/files/perfil_7.jpg") }
        vm.estado.value.mensaje shouldBe "Foto guardada en el teléfono"

        foto.value = "/files/perfil_7.jpg"
        vm.estado.value.foto shouldBe "/files/perfil_7.jpg"

        coEvery { almacen.guardarFotoPerfil("content://rota", 7) } returns null
        vm.onFotoSeleccionada("content://rota")
        vm.estado.value.error shouldBe "No se pudo guardar la foto"

        vm.quitarFoto()
        coVerify { auth.guardarFotoPerfil(7, null) }
    }
})
