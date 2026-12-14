package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.dto.CambioPasswordRequest;
import cl.duoc.tacticaldev.dto.PerfilRequest;
import cl.duoc.tacticaldev.dto.UsuarioRequest;
import cl.duoc.tacticaldev.dto.RecuperarPasswordRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.Rol;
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

/** Pruebas de recuperar contraseña, editar perfil y la regla del último administrador. */
class UsuarioServiceTest {

    private final UsuarioRepository repo = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UsuarioService service = new UsuarioService(repo, encoder);
    private Usuario tomas;

    @BeforeEach
    void datos() {
        tomas = new Usuario();
        tomas.setId(2L);
        tomas.setNombre("Tomás Técnico");
        tomas.setEmail("tecnico@tacticaldev.cl");
        tomas.setTelefono("+56900000000");
        tomas.setRol(Rol.OPERARIO);
        tomas.setPasswordHash(encoder.encode("Opera1234"));
        when(repo.findByEmailIgnoreCase("tecnico@tacticaldev.cl")).thenReturn(Optional.of(tomas));
        when(repo.findById(2L)).thenReturn(Optional.of(tomas));
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void recuperarConTelefonoCorrectoCambiaLaContrasena() {
        service.recuperarPassword(new RecuperarPasswordRequest("tecnico@tacticaldev.cl", "56900000000", "Nueva1234"));
        assertTrue(encoder.matches("Nueva1234", tomas.getPasswordHash()));
    }

    @Test
    void recuperarConTelefonoDistintoFalla() {
        ApiException e = assertThrows(ApiException.class, () -> service.recuperarPassword(
                new RecuperarPasswordRequest("tecnico@tacticaldev.cl", "+56911111111", "Nueva1234")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(encoder.matches("Opera1234", tomas.getPasswordHash()));
    }

    @Test
    void recuperarConCorreoInexistenteDa404() {
        when(repo.findByEmailIgnoreCase("nadie@x.cl")).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.recuperarPassword(
                new RecuperarPasswordRequest("nadie@x.cl", "+56900000000", "Nueva1234")));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    @Test
    void recuperarConContrasenaDebilFalla() {
        assertThrows(ApiException.class, () -> service.recuperarPassword(
                new RecuperarPasswordRequest("tecnico@tacticaldev.cl", "+56900000000", "corta")));
    }

    @Test
    void perfilCambiaNombreYTelefonoSinTocarElRol() {
        var r = service.actualizarPerfil(2L, new PerfilRequest("Tomás Pérez", "+56912345678"));
        assertEquals("Tomás Pérez", r.nombre());
        assertEquals("+56912345678", r.telefono());
        assertEquals(Rol.OPERARIO, r.rol());
    }

    @Test
    void cambiarPasswordSoloConLaActualCorrecta() {
        assertThrows(ApiException.class, () ->
                service.cambiarPassword(2L, new CambioPasswordRequest("Incorrecta1", "Nueva1234")));
        assertThrows(ApiException.class, () ->
                service.cambiarPassword(2L, new CambioPasswordRequest("Opera1234", "Opera1234")));
        service.cambiarPassword(2L, new CambioPasswordRequest("Opera1234", "Nueva1234"));
        assertTrue(encoder.matches("Nueva1234", tomas.getPasswordHash()));
    }

    @Test
    void registroSinTelefonoFalla() {
        ApiException e = assertThrows(ApiException.class, () -> service.registrarCliente(
                new UsuarioRequest("Ana", "ana@x.cl", "Clave1234", " ", null, null, true)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void noSePuedeEliminarAlUnicoAdministrador() {
        Usuario admin = new Usuario();
        admin.setId(9L);
        admin.setRol(Rol.ADMINISTRADOR);
        when(repo.findById(9L)).thenReturn(Optional.of(admin));
        when(repo.findByRolOrderByNombreAsc(Rol.ADMINISTRADOR)).thenReturn(List.of(admin));
        ApiException e = assertThrows(ApiException.class, () -> service.eliminar(9L));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        verify(repo, never()).delete(any());
    }
}
