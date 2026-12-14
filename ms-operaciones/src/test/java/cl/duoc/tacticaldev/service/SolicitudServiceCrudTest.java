package cl.duoc.tacticaldev.service;

import cl.duoc.tacticaldev.client.UsuarioClient;
import cl.duoc.tacticaldev.client.UsuarioDto;
import cl.duoc.tacticaldev.dto.AsignarRequest;
import cl.duoc.tacticaldev.dto.SolicitudRequest;
import cl.duoc.tacticaldev.dto.SolicitudUpdateRequest;
import cl.duoc.tacticaldev.exception.ApiException;
import cl.duoc.tacticaldev.model.*;
import cl.duoc.tacticaldev.repository.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Crear, editar, cancelar y asignar solicitudes (cliente y supervisor). */
class SolicitudServiceCrudTest {

    private final SolicitudRepository repo = mock(SolicitudRepository.class);
    private final PuntoVentaService puntos = mock(PuntoVentaService.class);
    private final EquipoService equipos = mock(EquipoService.class);
    private final UsuarioClient usuarios = mock(UsuarioClient.class);
    private final SolicitudService service = new SolicitudService(repo, puntos, equipos, usuarios, new VerificacionService());

    private PuntoVenta local;
    private Equipo instalada;
    private Equipo enBodega;
    private Solicitud pendiente;

    @BeforeEach
    void datos() {
        local = new PuntoVenta();
        local.setId(1L);
        local.setClienteId(6L);
        instalada = new Equipo();
        instalada.setId(5L);
        instalada.setCodigo("VF-0001");
        instalada.setPuntoVenta(local);
        enBodega = new Equipo();
        enBodega.setId(8L);
        enBodega.setTipo(TipoEquipo.CONSERVADORA);
        pendiente = new Solicitud();
        pendiente.setId(10L);
        pendiente.setTipo(TipoSolicitud.EQUIPO_NUEVO);
        pendiente.setTipoEquipoSolicitado(TipoEquipo.CONSERVADORA);
        pendiente.setPuntoVenta(local);
        when(puntos.buscar(1L)).thenReturn(local);
        when(equipos.buscar(5L)).thenReturn(instalada);
        when(equipos.buscar(8L)).thenReturn(enBodega);
        when(repo.findById(10L)).thenReturn(Optional.of(pendiente));
        when(repo.save(any(Solicitud.class))).thenAnswer(i -> i.getArgument(0));
        when(usuarios.buscar(6L)).thenReturn(Optional.of(new UsuarioDto(6L, "Don Pepe", "c@m.cl", "CLIENTE", null, true)));
        when(usuarios.buscar(7L)).thenReturn(Optional.of(new UsuarioDto(7L, "Vale", "v@t.cl", "OPERARIO", "VENDEDOR", true)));
    }

    private SolicitudRequest req(TipoSolicitud tipo, Long equipoId, TipoEquipo tipoEquipo) {
        return new SolicitudRequest(tipo, "  La vitrina no enfría bien  ", 6L, 1L, equipoId, tipoEquipo, null);
    }

    // ---------- crear ----------

    @Test
    void reparacionMarcaElEquipoConFalla() {
        var r = service.crear(req(TipoSolicitud.REPARACION, 5L, null));
        assertEquals("La vitrina no enfría bien", r.descripcion());
        assertEquals("Don Pepe", r.clienteNombre());
        assertEquals(EstadoEquipo.CON_FALLA, instalada.getEstado());
        verify(equipos).guardar(instalada);
    }

    @Test
    void retiroNoCambiaElEstadoDelEquipoYSinNombreUsaElId() {
        when(usuarios.buscar(6L)).thenReturn(Optional.empty());
        var r = service.crear(req(TipoSolicitud.RETIRO, 5L, null));
        assertEquals("Cliente #6", r.clienteNombre());
        assertEquals(EstadoEquipo.OPERATIVO, instalada.getEstado());
    }

    @Test
    void equipoNuevoExigeElTipoDeEquipo() {
        assertThrows(ApiException.class, () -> service.crear(req(TipoSolicitud.EQUIPO_NUEVO, null, null)));
        var r = service.crear(req(TipoSolicitud.EQUIPO_NUEVO, null, TipoEquipo.CONSERVADORA));
        assertEquals(TipoEquipo.CONSERVADORA, r.tipoEquipoSolicitado());
    }

    @Test
    void reglasAlCrearSobreElLocalYElEquipo() {
        // local de otro cliente
        local.setClienteId(99L);
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class,
                () -> service.crear(req(TipoSolicitud.REPARACION, 5L, null))).getStatus());
        local.setClienteId(6L);
        // sin equipo
        assertThrows(ApiException.class, () -> service.crear(req(TipoSolicitud.REPARACION, null, null)));
        // equipo en bodega (no está en el local)
        assertThrows(ApiException.class, () -> service.crear(req(TipoSolicitud.REPARACION, 8L, null)));
        // equipo instalado en otro local
        PuntoVenta otro = new PuntoVenta();
        otro.setId(2L);
        instalada.setPuntoVenta(otro);
        assertThrows(ApiException.class, () -> service.crear(req(TipoSolicitud.REPARACION, 5L, null)));
        instalada.setPuntoVenta(local);
        // ya tiene una solicitud abierta
        when(repo.existsByEquipoIdAndEstadoIn(eq(5L), any())).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> service.crear(req(TipoSolicitud.REPARACION, 5L, null))).getStatus());
    }

    // ---------- editar / cancelar ----------

    @Test
    void soloSeEditaOCancelaUnaSolicitudPendiente() {
        assertEquals("Ahora también hace ruido", service.actualizar(10L,
                new SolicitudUpdateRequest(" Ahora también hace ruido ")).descripcion());
        service.eliminar(10L);
        verify(repo).delete(pendiente);

        pendiente.setEstado(EstadoSolicitud.ASIGNADA);
        assertThrows(ApiException.class, () -> service.actualizar(10L, new SolicitudUpdateRequest("Otra descripción")));
        assertThrows(ApiException.class, () -> service.eliminar(10L));
    }

    @Test
    void solicitudInexistenteDa404() {
        when(repo.findById(50L)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class, () -> service.obtener(50L)).getStatus());
        assertEquals(10L, service.obtener(10L).id());
    }

    // ---------- asignar equipo nuevo ----------

    @Test
    void asignarEquipoNuevoReservaUnEquipoDeBodega() {
        var r = service.asignar(10L, new AsignarRequest(7L, 8L));
        assertEquals(EstadoSolicitud.ASIGNADA, r.estado());
        assertEquals(8L, r.equipo().id());
        assertNotNull(pendiente.getFechaAsignacion());
        // reasignar el mismo equipo a otro operario no choca con su propia reserva
        when(repo.existsByEquipoIdAndEstadoIn(eq(8L), any())).thenReturn(true);
        assertEquals(EstadoSolicitud.ASIGNADA, service.asignar(10L, new AsignarRequest(7L, 8L)).estado());
    }

    @Test
    void reglasDelEquipoAlAsignarUnEquipoNuevo() {
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(7L, null)));
        // instalado en un local
        enBodega.setPuntoVenta(local);
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(7L, 8L)));
        enBodega.setPuntoVenta(null);
        // con falla
        enBodega.setEstado(EstadoEquipo.CON_FALLA);
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(7L, 8L)));
        enBodega.setEstado(EstadoEquipo.OPERATIVO);
        // tipo distinto al pedido
        enBodega.setTipo(TipoEquipo.VITRINA_FREEZER);
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(7L, 8L)));
        enBodega.setTipo(TipoEquipo.CONSERVADORA);
        // reservado por otra solicitud
        when(repo.existsByEquipoIdAndEstadoIn(eq(8L), any())).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> service.asignar(10L, new AsignarRequest(7L, 8L))).getStatus());
    }

    @Test
    void noSeAsignaUnaSolicitudCerradaNiAUnOperarioInactivo() {
        when(usuarios.buscar(4L)).thenReturn(Optional.of(new UsuarioDto(4L, "X", "x@t.cl", "OPERARIO", "VENDEDOR", false)));
        assertThrows(ApiException.class, () -> service.asignar(10L, new AsignarRequest(4L, 8L)));
        pendiente.setEstado(EstadoSolicitud.COMPLETADA);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> service.asignar(10L, new AsignarRequest(7L, 8L))).getStatus());
    }

    // ---------- listar ----------

    @Test
    void listarAplicaLosFiltros() {
        Solicitud asignada = new Solicitud();
        asignada.setEstado(EstadoSolicitud.ASIGNADA);
        asignada.setPuntoVenta(local);
        when(repo.findByClienteIdOrderByFechaCreacionDesc(6L)).thenReturn(List.of(pendiente, asignada));
        when(repo.findByOperarioIdOrderByFechaCreacionDesc(7L)).thenReturn(List.of(asignada));
        when(repo.findByEstadoOrderByFechaCreacionDesc(EstadoSolicitud.PENDIENTE)).thenReturn(List.of(pendiente));
        when(repo.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of(pendiente, asignada));
        assertEquals(2, service.listar(6L, null, null).size());
        assertEquals(1, service.listar(6L, null, EstadoSolicitud.PENDIENTE).size());
        assertEquals(1, service.listar(null, 7L, EstadoSolicitud.ASIGNADA).size());
        assertEquals(1, service.listar(null, null, EstadoSolicitud.PENDIENTE).size());
        assertEquals(2, service.listar(null, null, null).size());
        verify(repo, never()).findById(anyLong());
    }
}
