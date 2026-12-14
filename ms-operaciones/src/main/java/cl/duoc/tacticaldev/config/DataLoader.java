package cl.duoc.tacticaldev.config;

import cl.duoc.tacticaldev.model.*;
import cl.duoc.tacticaldev.repository.EquipoRepository;
import cl.duoc.tacticaldev.repository.PuntoVentaRepository;
import cl.duoc.tacticaldev.repository.SolicitudRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import cl.duoc.tacticaldev.client.UsuarioClient;
import cl.duoc.tacticaldev.client.UsuarioDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Datos FICTICIOS de ms-operaciones (puntos, equipos y solicitudes). Los clientes se piden a ms-usuarios.
 * Datos FICTICIOS de demostración (el caso prohíbe datos reales).
 * Se insertan solo si la base está vacía.
 *
 * Punto 1: coordenadas aproximadas de la sede Duoc UC Plaza Oeste (defensa con celular físico).
 * Punto 3: ubicación por defecto del emulador de Android (Googleplex), para que la
 *          verificación GPS funcione en el emulador sin configurar nada.
 */
@Component
@Order(1)
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);
    private final UsuarioClient usuarios;
    private final PuntoVentaRepository puntoRepo;
    private final EquipoRepository equipoRepo;
    private final SolicitudRepository solicitudRepo;

    public DataLoader(UsuarioClient usuarios, PuntoVentaRepository puntoRepo, EquipoRepository equipoRepo,
                      SolicitudRepository solicitudRepo) {
        this.usuarios = usuarios;
        this.puntoRepo = puntoRepo;
        this.equipoRepo = equipoRepo;
        this.solicitudRepo = solicitudRepo;
    }

    @Override
    public void run(String... args) {
        if (puntoRepo.count() > 0) return;
        List<UsuarioDto> clientes;
        try {
            clientes = usuarios.listar("CLIENTE");
        } catch (Exception e) {
            log.warn("ms-usuarios no responde; no se cargan datos de ejemplo: {}", e.getMessage());
            return;
        }
        UsuarioDto donPepe = cliente(clientes, "cliente@minimarket.cl");
        UsuarioDto laEsquina = cliente(clientes, "cliente2@minimarket.cl");
        if (donPepe == null || laEsquina == null) {
            log.warn("Faltan los clientes de ejemplo en ms-usuarios; no se cargan datos de ejemplo");
            return;
        }

        // ---------- Puntos de venta ----------
        PuntoVenta p1 = punto("Minimarket Don Pepe - Sede", "Av. Ficticia 1501", "Cerrillos", -33.5167, -70.7160, 400, donPepe.id());
        PuntoVenta p2 = punto("Minimarket Don Pepe - Villa", "Pasaje Inventado 742", "Maipú", -33.5110, -70.7580, 100, donPepe.id());
        PuntoVenta p3 = punto("Almacén La Esquina (Emulador)", "Calle Demo 1600", "Mountain View", 37.4220, -122.0841, 300, laEsquina.id());

        // ---------- Equipos ----------
        equipo("VF-0001", TipoEquipo.VITRINA_FREEZER, "FrioMax", "VF-300", EstadoEquipo.OPERATIVO, p1);
        Equipo e2 = equipo("CN-0002", TipoEquipo.CONSERVADORA, "PolarCool", "CN-120", EstadoEquipo.CON_FALLA, p1);
        equipo("VF-0003", TipoEquipo.VITRINA_FREEZER, "FrioMax", "VF-450", EstadoEquipo.OPERATIVO, p2);
        equipo("VF-0004", TipoEquipo.VITRINA_FREEZER, "FrioMax", "VF-300", EstadoEquipo.OPERATIVO, null); // bodega
        equipo("CN-0005", TipoEquipo.CONSERVADORA, "PolarCool", "CN-200", EstadoEquipo.OPERATIVO, null);   // bodega
        Equipo e6 = equipo("VF-0006", TipoEquipo.VITRINA_FREEZER, "IceLine", "IL-500", EstadoEquipo.OPERATIVO, p3);

        // ---------- Solicitudes de ejemplo ----------
        solicitud(TipoSolicitud.REPARACION, "La conservadora no enfría y hace un ruido fuerte al encender", donPepe, p1, e2);
        solicitud(TipoSolicitud.REVISION, "Revisión periódica programada de la vitrina", laEsquina, p3, e6);
    }

    private static UsuarioDto cliente(List<UsuarioDto> clientes, String email) {
        return clientes.stream().filter(c -> email.equalsIgnoreCase(c.email())).findFirst().orElse(null);
    }

    private PuntoVenta punto(String nombre, String dir, String comuna, double lat, double lon, int radio, Long clienteId) {
        PuntoVenta p = new PuntoVenta();
        p.setNombre(nombre);
        p.setDireccion(dir);
        p.setComuna(comuna);
        p.setLatitud(lat);
        p.setLongitud(lon);
        p.setRadioMetros(radio);
        p.setClienteId(clienteId);
        return puntoRepo.save(p);
    }

    private Equipo equipo(String codigo, TipoEquipo tipo, String marca, String modelo, EstadoEquipo estado, PuntoVenta pv) {
        Equipo e = new Equipo();
        e.setCodigo(codigo);
        e.setTipo(tipo);
        e.setMarca(marca);
        e.setModelo(modelo);
        e.setEstado(estado);
        e.setPuntoVenta(pv);
        return equipoRepo.save(e);
    }

    private void solicitud(TipoSolicitud tipo, String descripcion, UsuarioDto cliente, PuntoVenta pv, Equipo equipo) {
        Solicitud s = new Solicitud();
        s.setTipo(tipo);
        s.setDescripcion(descripcion);
        s.setClienteId(cliente.id());
        s.setClienteNombre(cliente.nombre());
        s.setPuntoVenta(pv);
        s.setEquipo(equipo);
        solicitudRepo.save(s);
    }
}
