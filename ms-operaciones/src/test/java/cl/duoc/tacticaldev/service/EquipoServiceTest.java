package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.dto.EquipoRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.*;
import cl.duoc.tacticaldev.repository.EquipoRepository;
import cl.duoc.tacticaldev.repository.SolicitudRepository;
import cl.duoc.tacticaldev.repository.VisitaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** CRUD de equipos (rol Administrador) y su historial de visitas. */
class EquipoServiceTest {

    private final EquipoRepository repo = mock(EquipoRepository.class);
    private final PuntoVentaService puntos = mock(PuntoVentaService.class);
    private final SolicitudRepository solicitudRepo = mock(SolicitudRepository.class);
    private final VisitaRepository visitaRepo = mock(VisitaRepository.class);
    private final EquipoService service = new EquipoService(repo, puntos, solicitudRepo, visitaRepo);
    private Equipo vitrina;
    private PuntoVenta local;

    @BeforeEach
    void datos() {
        local = new PuntoVenta();
        local.setId(1L);
        local.setNombre("Minimarket");
        vitrina = new Equipo();
        vitrina.setId(5L);
        vitrina.setCodigo("VF-0001");
        when(repo.findById(5L)).thenReturn(Optional.of(vitrina));
        when(repo.save(any(Equipo.class))).thenAnswer(i -> i.getArgument(0));
        when(puntos.buscar(1L)).thenReturn(local);
    }

    @Test
    void crearNormalizaElCodigoYQuedaOperativoEnBodega() {
        var r = service.crear(new EquipoRequest(" vf-0002 ", TipoEquipo.VITRINA_FREEZER, " Fogel ", " V-300 ", null, null));
        assertEquals("VF-0002", r.codigo());
        assertEquals("Fogel", r.marca());
        assertEquals(EstadoEquipo.OPERATIVO, r.estado());
        assertNull(r.puntoVentaId());
    }

    @Test
    void crearInstaladoEnUnLocal() {
        var r = service.crear(new EquipoRequest("CO-0001", TipoEquipo.CONSERVADORA, "Fogel", "C1",
                EstadoEquipo.CON_FALLA, 1L));
        assertEquals(1L, r.puntoVentaId());
        assertEquals("Minimarket", r.puntoVentaNombre());
        assertEquals(EstadoEquipo.CON_FALLA, r.estado());
    }

    @Test
    void crearConCodigoRepetidoDa409() {
        when(repo.existsByCodigoIgnoreCase("vf-0001")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class, () -> service.crear(
                new EquipoRequest("vf-0001", TipoEquipo.VITRINA_FREEZER, "F", "M", null, null)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertTrue(e.getMessage().contains("VF-0001"));
    }

    @Test
    void actualizarPermiteMantenerSuPropioCodigo() {
        var r = service.actualizar(5L, new EquipoRequest("vf-0001", TipoEquipo.VITRINA_FREEZER, "F", "M2", null, null));
        assertEquals("M2", r.modelo());
        verify(repo, never()).existsByCodigoIgnoreCase(any());
    }

    @Test
    void actualizarAUnCodigoDeOtroEquipoDa409() {
        when(repo.existsByCodigoIgnoreCase("VF-0009")).thenReturn(true);
        assertThrows(ApiException.class, () -> service.actualizar(5L,
                new EquipoRequest("VF-0009", TipoEquipo.VITRINA_FREEZER, "F", "M", null, null)));
        when(repo.existsByCodigoIgnoreCase("VF-0010")).thenReturn(false);
        assertEquals("VF-0010", service.actualizar(5L,
                new EquipoRequest("VF-0010", TipoEquipo.VITRINA_FREEZER, "F", "M", null, null)).codigo());
    }

    @Test
    void eliminarSoloSiNoTieneHistorial() {
        when(solicitudRepo.existsByEquipoId(5L)).thenReturn(true);
        ApiException e = assertThrows(ApiException.class, () -> service.eliminar(5L));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        when(solicitudRepo.existsByEquipoId(5L)).thenReturn(false);
        service.eliminar(5L);
        verify(repo).delete(vitrina);
    }

    @Test
    void listarPorLocalEnBodegaOTodos() {
        when(repo.findByPuntoVentaIdOrderByCodigoAsc(1L)).thenReturn(List.of(vitrina));
        when(repo.findByPuntoVentaIsNullOrderByCodigoAsc()).thenReturn(List.of());
        when(repo.findAll()).thenReturn(List.of(vitrina, new Equipo()));
        assertEquals(1, service.listar(1L, null).size());
        assertEquals(0, service.listar(null, true).size());
        assertEquals(2, service.listar(null, false).size());
        assertEquals(2, service.listar(null, null).size());
    }

    @Test
    void obtenerHistorialYErrorSiNoExiste() {
        when(visitaRepo.findBySolicitudEquipoIdOrderByFechaRegistroDesc(5L)).thenReturn(List.of());
        assertEquals("VF-0001", service.obtener(5L).codigo());
        assertTrue(service.historial(5L).isEmpty());
        when(repo.findById(8L)).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.historial(8L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
