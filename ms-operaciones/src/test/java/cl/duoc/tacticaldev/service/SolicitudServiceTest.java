package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.client.UsuarioClient;
import cl.duoc.tacticaldev.client.UsuarioDto;
import cl.duoc.tacticaldev.dto.AsignarRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.*;
import cl.duoc.tacticaldev.repository.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Asignar una solicitud usa los datos del operario que entrega ms-usuarios. */
class SolicitudServiceTest {

    private final SolicitudRepository repo = mock(SolicitudRepository.class);
    private final UsuarioClient usuarios = mock(UsuarioClient.class);
    private final SolicitudService service = new SolicitudService(repo, mock(PuntoVentaService.class),
            mock(EquipoService.class), usuarios, new VerificacionService());
    private Solicitud reparacion;

    @BeforeEach
    void datos() {
        PuntoVenta pv = new PuntoVenta();
        pv.setId(1L);
        reparacion = new Solicitud();
        reparacion.setId(10L);
        reparacion.setTipo(TipoSolicitud.REPARACION);
        reparacion.setPuntoVenta(pv);
        when(repo.findById(10L)).thenReturn(Optional.of(reparacion));
        when(repo.save(any(Solicitud.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void unTecnicoPuedeTomarUnaReparacion() {
        when(usuarios.buscar(3L)).thenReturn(Optional.of(
                new UsuarioDto(3L, "Tomás Técnico", "t@t.cl", "OPERARIO", "TECNICO", true)));
        var r = service.asignar(10L, new AsignarRequest(3L, null));
        assertEquals(EstadoSolicitud.ASIGNADA, r.estado());
        assertEquals("Tomás Técnico", r.operarioNombre());
    }

    @Test
    void unVendedorNoPuedeTomarUnaReparacion() {
        when(usuarios.buscar(4L)).thenReturn(Optional.of(
                new UsuarioDto(4L, "Valentina", "v@t.cl", "OPERARIO", "VENDEDOR", true)));
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(4L, null)));
    }

    @Test
    void unClienteOUnUsuarioInexistenteNoSePuedenAsignar() {
        when(usuarios.buscar(6L)).thenReturn(Optional.of(
                new UsuarioDto(6L, "Don Pepe", "c@m.cl", "CLIENTE", null, true)));
        when(usuarios.buscar(99L)).thenReturn(Optional.empty());
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(6L, null)));
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(99L, null)));
    }
}
