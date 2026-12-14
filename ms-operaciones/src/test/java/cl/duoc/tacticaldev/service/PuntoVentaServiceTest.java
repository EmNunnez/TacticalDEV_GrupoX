package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.dto.PuntoVentaRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.PuntoVenta;
import cl.duoc.tacticaldev.repository.EquipoRepository;
import cl.duoc.tacticaldev.repository.PuntoVentaRepository;
import cl.duoc.tacticaldev.repository.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** CRUD de puntos de venta: no se borra un local con equipos o historial. */
class PuntoVentaServiceTest {

    private final PuntoVentaRepository repo = mock(PuntoVentaRepository.class);
    private final EquipoRepository equipoRepo = mock(EquipoRepository.class);
    private final SolicitudRepository solicitudRepo = mock(SolicitudRepository.class);
    private final PuntoVentaService service = new PuntoVentaService(repo, equipoRepo, solicitudRepo);
    private PuntoVenta local;

    @BeforeEach
    void datos() {
        local = new PuntoVenta();
        local.setId(1L);
        local.setNombre("Minimarket");
        local.setClienteId(6L);
        when(repo.findById(1L)).thenReturn(Optional.of(local));
        when(repo.save(any(PuntoVenta.class))).thenAnswer(i -> i.getArgument(0));
    }

    private PuntoVentaRequest req(String nombre) {
        return new PuntoVentaRequest(nombre, " Av. Siempre Viva 123 ", " Maipú ", -33.5, -70.7, 80, 6L);
    }

    @Test
    void crearYActualizarRecortanLosTextos() {
        var creado = service.crear(req("  Botillería Sol  "));
        assertEquals("Botillería Sol", creado.nombre());
        assertEquals("Maipú", creado.comuna());
        assertEquals(80, creado.radioMetros());
        var editado = service.actualizar(1L, req("Minimarket Nuevo"));
        assertEquals(1L, editado.id());
        assertEquals("Minimarket Nuevo", editado.nombre());
    }

    @Test
    void listarTodosOSoloLosDeUnCliente() {
        when(repo.findAll()).thenReturn(List.of(local, new PuntoVenta()));
        when(repo.findByClienteIdOrderByNombreAsc(6L)).thenReturn(List.of(local));
        assertEquals(2, service.listar(null).size());
        assertEquals(1, service.listar(6L).size());
        assertEquals("Minimarket", service.obtener(1L).nombre());
    }

    @Test
    void noSeEliminaConEquiposInstalados() {
        when(equipoRepo.existsByPuntoVentaId(1L)).thenReturn(true);
        ApiException e = assertThrows(ApiException.class, () -> service.eliminar(1L));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        verify(repo, never()).delete(any());
    }

    @Test
    void noSeEliminaConHistorialDeSolicitudes() {
        when(solicitudRepo.existsByPuntoVentaId(1L)).thenReturn(true);
        assertThrows(ApiException.class, () -> service.eliminar(1L));
    }

    @Test
    void sinEquiposNiHistorialSeElimina() {
        service.eliminar(1L);
        verify(repo).delete(local);
    }

    @Test
    void localInexistenteDa404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.obtener(9L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
