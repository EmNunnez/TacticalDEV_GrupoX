package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.dto.ValidarRequest;
import cl.duoc.tacticaldev.dto.VisitaRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.*;
import cl.duoc.tacticaldev.repository.VisitaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Regla central del caso: la foto y el GPS se verifican en el servidor.
 * Una visita fuera del radio queda SOSPECHOSA y el supervisor decide.
 */
class VisitaServiceTest {

    private final VisitaRepository repo = mock(VisitaRepository.class);
    private final SolicitudService solicitudes = mock(SolicitudService.class);
    private final EquipoService equipos = mock(EquipoService.class);
    private final VisitaService service = new VisitaService(repo, solicitudes, equipos, new VerificacionService());

    private PuntoVenta local;
    private Equipo vitrina;
    private Solicitud solicitud;

    @BeforeEach
    void datos() {
        local = new PuntoVenta();
        local.setId(1L);
        local.setNombre("Minimarket Don Pepe");
        local.setLatitud(-33.5);
        local.setLongitud(-70.7);
        local.setRadioMetros(100);
        vitrina = new Equipo();
        vitrina.setId(5L);
        vitrina.setCodigo("VF-0001");
        solicitud = new Solicitud();
        solicitud.setId(10L);
        solicitud.setTipo(TipoSolicitud.REPARACION);
        solicitud.setEstado(EstadoSolicitud.ASIGNADA);
        solicitud.setOperarioId(3L);
        solicitud.setOperarioNombre("Tomás");
        solicitud.setPuntoVenta(local);
        solicitud.setEquipo(vitrina);
        when(solicitudes.buscar(10L)).thenReturn(solicitud);
        when(repo.findByIdLocal(any())).thenReturn(Optional.empty());
        when(repo.save(any(Visita.class))).thenAnswer(i -> i.getArgument(0));
    }

    private VisitaRequest visita(double lat, double lon, boolean simulada, LocalDateTime captura) {
        return new VisitaRequest("uuid-1", 10L, 3L, EstadoEquipo.OPERATIVO, "Se cambió el termostato",
                "Zm90bw==", lat, lon, 10.0, simulada, captura, 18.5);
    }

    private Visita visitaGuardada(EstadoValidacion estado, boolean verificada) {
        Visita v = new Visita();
        v.setId(20L);
        v.setSolicitud(solicitud);
        v.setEstadoEquipo(EstadoEquipo.OPERATIVO);
        v.setEstadoValidacion(estado);
        v.setUbicacionVerificada(verificada);
        when(repo.findById(20L)).thenReturn(Optional.of(v));
        return v;
    }

    // ---------- registrar ----------

    @Test
    void fotoDentroDelRadioCompletaLaSolicitud() {
        var r = service.registrar(visita(-33.5, -70.7, false, LocalDateTime.now()));
        assertTrue(r.ubicacionVerificada());
        assertEquals(EstadoValidacion.PENDIENTE, r.estadoValidacion());
        assertEquals(EstadoSolicitud.COMPLETADA, solicitud.getEstado());
        verify(solicitudes).guardar(solicitud);
    }

    @Test
    void fotoLejosDelLocalQuedaSospechosaYLaSolicitudSigueAsignada() {
        var r = service.registrar(visita(-33.6, -70.7, false, LocalDateTime.now()));
        assertFalse(r.ubicacionVerificada());
        assertEquals(EstadoValidacion.SOSPECHOSA, r.estadoValidacion());
        assertEquals(EstadoSolicitud.ASIGNADA, solicitud.getEstado());
    }

    @Test
    void gpsSimuladoQuedaSospechoso() {
        var r = service.registrar(visita(-33.5, -70.7, true, LocalDateTime.now()));
        assertEquals(EstadoValidacion.SOSPECHOSA, r.estadoValidacion());
    }

    @Test
    void siLaAppReintentaNoSeDuplicaLaVisita() {
        Visita existente = visitaGuardada(EstadoValidacion.PENDIENTE, true);
        when(repo.findByIdLocal("uuid-1")).thenReturn(Optional.of(existente));
        var r = service.registrar(visita(-33.5, -70.7, false, LocalDateTime.now()));
        assertEquals(20L, r.id());
        verify(repo, never()).save(any());
    }

    @Test
    void noSeRegistraSiLaSolicitudNoEstaAsignada() {
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        ApiException e = assertThrows(ApiException.class,
                () -> service.registrar(visita(-33.5, -70.7, false, LocalDateTime.now())));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void otroOperarioNoPuedeRegistrarLaVisita() {
        solicitud.setOperarioId(99L);
        ApiException e = assertThrows(ApiException.class,
                () -> service.registrar(visita(-33.5, -70.7, false, LocalDateTime.now())));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    }

    @Test
    void fotoConMasDe72HorasSeRechaza() {
        ApiException e = assertThrows(ApiException.class,
                () -> service.registrar(visita(-33.5, -70.7, false, LocalDateTime.now().minusDays(4))));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    // ---------- validar ----------

    @Test
    void aprobarUnaReparacionCierraLaSolicitudYActualizaElEquipo() {
        solicitud.setEstado(EstadoSolicitud.COMPLETADA);
        vitrina.setEstado(EstadoEquipo.CON_FALLA);
        visitaGuardada(EstadoValidacion.PENDIENTE, true);
        var r = service.validar(20L, new ValidarRequest(true, null));
        assertEquals(EstadoValidacion.VALIDADA, r.estadoValidacion());
        assertEquals(EstadoSolicitud.VALIDADA, solicitud.getEstado());
        assertNotNull(solicitud.getFechaCierre());
        assertEquals(EstadoEquipo.OPERATIVO, vitrina.getEstado());
        verify(equipos).guardar(vitrina);
    }

    @Test
    void aprobarUnEquipoNuevoLoInstalaEnElLocal() {
        solicitud.setTipo(TipoSolicitud.EQUIPO_NUEVO);
        visitaGuardada(EstadoValidacion.PENDIENTE, true);
        service.validar(20L, new ValidarRequest(true, "ok"));
        assertSame(local, vitrina.getPuntoVenta());
    }

    @Test
    void aprobarUnRetiroDejaElEquipoRetiradoYSinLocal() {
        solicitud.setTipo(TipoSolicitud.RETIRO);
        vitrina.setPuntoVenta(local);
        visitaGuardada(EstadoValidacion.PENDIENTE, true);
        service.validar(20L, new ValidarRequest(true, "ok"));
        assertNull(vitrina.getPuntoVenta());
        assertEquals(EstadoEquipo.RETIRADO, vitrina.getEstado());
    }

    @Test
    void aprobarSinEquipoAsociadoNoFalla() {
        solicitud.setEquipo(null);
        visitaGuardada(EstadoValidacion.PENDIENTE, true);
        service.validar(20L, new ValidarRequest(true, "ok"));
        verify(equipos, never()).guardar(any());
    }

    @Test
    void aprobarUnaSospechosaExigeJustificacion() {
        visitaGuardada(EstadoValidacion.SOSPECHOSA, false);
        ApiException e = assertThrows(ApiException.class,
                () -> service.validar(20L, new ValidarRequest(true, "  ")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        var r = service.validar(20L, new ValidarRequest(true, "El local cambió de dirección"));
        assertEquals(EstadoValidacion.VALIDADA, r.estadoValidacion());
    }

    @Test
    void noSeApruebaSiLaSolicitudYaSeCerroConOtraVisita() {
        solicitud.setEstado(EstadoSolicitud.VALIDADA);
        visitaGuardada(EstadoValidacion.PENDIENTE, true);
        ApiException e = assertThrows(ApiException.class,
                () -> service.validar(20L, new ValidarRequest(true, null)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void rechazarExigeMotivoYDevuelveLaSolicitudAlOperario() {
        solicitud.setEstado(EstadoSolicitud.COMPLETADA);
        visitaGuardada(EstadoValidacion.PENDIENTE, true);
        assertThrows(ApiException.class, () -> service.validar(20L, new ValidarRequest(false, null)));
        var r = service.validar(20L, new ValidarRequest(false, "La foto está borrosa"));
        assertEquals(EstadoValidacion.RECHAZADA, r.estadoValidacion());
        assertEquals(EstadoSolicitud.ASIGNADA, solicitud.getEstado());
        assertEquals("La foto está borrosa", r.comentarioSupervisor());
    }

    @Test
    void rechazarUnaSospechosaNoCambiaLaSolicitud() {
        visitaGuardada(EstadoValidacion.SOSPECHOSA, false);
        service.validar(20L, new ValidarRequest(false, "No estaba en el local"));
        assertEquals(EstadoSolicitud.ASIGNADA, solicitud.getEstado());
    }

    @Test
    void unaVisitaYaRevisadaNoSeVuelveAValidar() {
        visitaGuardada(EstadoValidacion.VALIDADA, true);
        ApiException e = assertThrows(ApiException.class,
                () -> service.validar(20L, new ValidarRequest(false, "x")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    // ---------- consultas ----------

    @Test
    void listarUsaElFiltroQueCorresponde() {
        Visita v = visitaGuardada(EstadoValidacion.PENDIENTE, true);
        when(repo.findByOperarioIdOrderByFechaRegistroDesc(3L)).thenReturn(List.of(v));
        when(repo.findBySolicitudIdOrderByFechaRegistroDesc(10L)).thenReturn(List.of(v));
        when(repo.findByEstadoValidacionOrderByFechaRegistroDesc(EstadoValidacion.SOSPECHOSA)).thenReturn(List.of());
        when(repo.findAllByOrderByFechaRegistroDesc()).thenReturn(List.of(v, v));
        assertEquals(1, service.listar(3L, null, null).size());
        assertEquals(1, service.listar(null, 10L, null).size());
        assertEquals(0, service.listar(null, null, EstadoValidacion.SOSPECHOSA).size());
        assertEquals(2, service.listar(null, null, null).size());
    }

    @Test
    void obtenerIncluyeLaFotoYSiNoExisteDa404() {
        Visita v = visitaGuardada(EstadoValidacion.PENDIENTE, true);
        v.setFotoBase64("Zm90bw==");
        assertEquals("Zm90bw==", service.obtener(20L).fotoBase64());
        when(repo.findById(77L)).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.obtener(77L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
