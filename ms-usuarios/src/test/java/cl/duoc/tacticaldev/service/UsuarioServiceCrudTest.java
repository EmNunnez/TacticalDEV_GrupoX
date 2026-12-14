package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.dto.LoginRequest;
import cl.duoc.tacticaldev.dto.UsuarioRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.Rol;
import cl.duoc.tacticaldev.model.TipoOperario;
import cl.duoc.tacticaldev.model.Usuario;
import cl.duoc.tacticaldev.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Login, listado y CRUD de usuarios (lo que usa el rol Administrador). */
class UsuarioServiceCrudTest {

    private final UsuarioRepository repo = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UsuarioService service = new UsuarioService(repo, encoder);
    private Usuario ana;

    @BeforeEach
    void datos() {
        ana = new Usuario();
        ana.setId(1L);
        ana.setNombre("Ana Cliente");
        ana.setEmail("ana@minimarket.cl");
        ana.setRol(Rol.CLIENTE);
        ana.setPasswordHash(encoder.encode("Cliente1234"));
        when(repo.findByEmailIgnoreCase("ana@minimarket.cl")).thenReturn(Optional.of(ana));
        when(repo.findById(1L)).thenReturn(Optional.of(ana));
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
    }

    // ---------- login ----------

    @Test
    void loginCorrectoDevuelveElUsuarioSinHash() {
        var r = service.login(new LoginRequest(" ana@minimarket.cl ", "Cliente1234"));
        assertEquals(1L, r.id());
        assertEquals(Rol.CLIENTE, r.rol());
    }

    @Test
    void loginConClaveIncorrectaOCorreoInexistenteDa401() {
        ApiException e1 = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("ana@minimarket.cl", "Mala1234")));
        assertEquals(HttpStatus.UNAUTHORIZED, e1.getStatus());
        when(repo.findByEmailIgnoreCase("nadie@x.cl")).thenReturn(Optional.empty());
        ApiException e2 = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("nadie@x.cl", "Cliente1234")));
        assertEquals(HttpStatus.UNAUTHORIZED, e2.getStatus());
    }

    @Test
    void loginDeUsuarioDesactivadoDa403() {
        ana.setActivo(false);
        ApiException e = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("ana@minimarket.cl", "Cliente1234")));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    }

    // ---------- listar / obtener ----------

    @Test
    void listarSinRolTraeTodosYConRolFiltra() {
        when(repo.findAll()).thenReturn(List.of(ana));
        when(repo.findByRolOrderByNombreAsc(Rol.OPERARIO)).thenReturn(List.of());
        assertEquals(1, service.listar(null).size());
        assertTrue(service.listar(Rol.OPERARIO).isEmpty());
    }

    @Test
    void obtenerUnUsuarioInexistenteDa404() {
        when(repo.findById(50L)).thenReturn(Optional.empty());
        assertEquals("Ana Cliente", service.obtener(1L).nombre());
        ApiException e = assertThrows(ApiException.class, () -> service.obtener(50L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    // ---------- crear ----------

    @Test
    void crearOperarioGuardaCorreoEnMinusculasYClaveCifrada() {
        when(repo.existsByEmailIgnoreCase("Tec@T.cl")).thenReturn(false);
        var r = service.crear(new UsuarioRequest(" Tomás ", "Tec@T.cl", "Opera1234", "+56911112222",
                Rol.OPERARIO, TipoOperario.TECNICO, null));
        assertEquals("Tomás", r.nombre());
        assertEquals("tec@t.cl", r.email());
        assertEquals(TipoOperario.TECNICO, r.tipoOperario());
        assertTrue(r.activo());
    }

    @Test
    void crearConCorreoRepetidoDa409() {
        when(repo.existsByEmailIgnoreCase("ana@minimarket.cl")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class, () -> service.crear(new UsuarioRequest(
                "Ana", "ana@minimarket.cl", "Clave1234", null, Rol.CLIENTE, null, true)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void crearSinClaveOConClaveDebilDa400() {
        assertThrows(ApiException.class, () -> service.crear(new UsuarioRequest(
                "Pedro", "p@x.cl", " ", null, Rol.CLIENTE, null, true)));
        assertThrows(ApiException.class, () -> service.crear(new UsuarioRequest(
                "Pedro", "p@x.cl", "solotexto", null, Rol.CLIENTE, null, true)));
    }

    @Test
    void unOperarioSinTipoNoSePuedeCrear() {
        ApiException e = assertThrows(ApiException.class, () -> service.crear(new UsuarioRequest(
                "Pedro", "p@x.cl", "Clave1234", null, Rol.OPERARIO, null, true)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void unSupervisorNoGuardaTipoDeOperario() {
        var r = service.crear(new UsuarioRequest("Sofía", "s@x.cl", "Clave1234", null,
                Rol.SUPERVISOR, TipoOperario.VENDEDOR, true));
        assertNull(r.tipoOperario());
    }

    @Test
    void registroPublicoSiempreCreaUnCliente() {
        var r = service.registrarCliente(new UsuarioRequest("Don Pepe", "pepe@x.cl", "Clave1234",
                "+56933334444", Rol.ADMINISTRADOR, null, false));
        assertEquals(Rol.CLIENTE, r.rol());
        assertTrue(r.activo());
    }

    // ---------- actualizar ----------

    @Test
    void actualizarSinClaveMantieneLaContrasena() {
        String hashAntes = ana.getPasswordHash();
        var r = service.actualizar(1L, new UsuarioRequest("Ana María", "ana@minimarket.cl", "",
                null, Rol.CLIENTE, null, false));
        assertEquals("Ana María", r.nombre());
        assertFalse(r.activo());
        assertEquals(hashAntes, ana.getPasswordHash());
    }

    @Test
    void actualizarConClaveNuevaLaCifra() {
        service.actualizar(1L, new UsuarioRequest("Ana", "ana@minimarket.cl", "Nueva1234",
                null, Rol.CLIENTE, null, null));
        assertTrue(encoder.matches("Nueva1234", ana.getPasswordHash()));
        assertThrows(ApiException.class, () -> service.actualizar(1L, new UsuarioRequest("Ana",
                "ana@minimarket.cl", "corta", null, Rol.CLIENTE, null, null)));
    }

    @Test
    void actualizarConCorreoDeOtroUsuarioDa409() {
        Usuario otro = new Usuario();
        otro.setId(7L);
        when(repo.findByEmailIgnoreCase("otro@x.cl")).thenReturn(Optional.of(otro));
        ApiException e = assertThrows(ApiException.class, () -> service.actualizar(1L,
                new UsuarioRequest("Ana", "otro@x.cl", null, null, Rol.CLIENTE, null, true)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    // ---------- eliminar ----------

    @Test
    void eliminarUnClienteLoBorra() {
        service.eliminar(1L);
        verify(repo).delete(ana);
    }

    @Test
    void sePuedeEliminarUnSupervisorSiHayOtro() {
        Usuario s1 = new Usuario();
        s1.setId(3L);
        s1.setRol(Rol.SUPERVISOR);
        when(repo.findById(3L)).thenReturn(Optional.of(s1));
        when(repo.findByRolOrderByNombreAsc(Rol.SUPERVISOR)).thenReturn(List.of(s1, new Usuario()));
        service.eliminar(3L);
        verify(repo).delete(s1);
    }

    @Test
    void recuperarEnCuentaSinTelefonoFalla() {
        ApiException e = assertThrows(ApiException.class, () -> service.recuperarPassword(
                new cl.duoc.tacticaldev.dto.RecuperarPasswordRequest("ana@minimarket.cl", "", "Nueva1234")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }
}
