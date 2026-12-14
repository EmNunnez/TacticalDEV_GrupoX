package cl.duoc.tacticaldev.config;

import cl.duoc.tacticaldev.model.*;
import cl.duoc.tacticaldev.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Usuarios FICTICIOS de ms-usuarios (los puntos, equipos y solicitudes los carga ms-operaciones).
 * Datos de demostración (el caso prohíbe datos reales). Se insertan solo si la tabla está vacía.
 */
@Component
@Order(1)
public class DataLoader implements CommandLineRunner {

    private final UsuarioRepository usuarioRepo;
    private final BCryptPasswordEncoder encoder;

    public DataLoader(UsuarioRepository usuarioRepo, BCryptPasswordEncoder encoder) {
        this.usuarioRepo = usuarioRepo;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        // El administrador se crea también en una base que ya tenía datos (versión anterior sin ese rol)
        if (!usuarioRepo.existsByEmailIgnoreCase("admin@tacticaldev.cl")) {
            usuario("Andrea Administradora", "admin@tacticaldev.cl", "Admin1234", Rol.ADMINISTRADOR, null);
        }
        if (usuarioRepo.count() > 1) return;

        // ---------- Usuarios (4 roles) ----------
        usuario("Sofía Supervisora", "supervisor@tacticaldev.cl", "Super1234", Rol.SUPERVISOR, null);
        usuario("Tomás Técnico", "tecnico@tacticaldev.cl", "Opera1234", Rol.OPERARIO, TipoOperario.TECNICO);
        usuario("Valentina Vendedora", "vendedor@tacticaldev.cl", "Opera1234", Rol.OPERARIO, TipoOperario.VENDEDOR);
        usuario("Tito Transportista", "transportista@tacticaldev.cl", "Opera1234", Rol.OPERARIO, TipoOperario.TRANSPORTISTA);
        usuario("Minimarket Don Pepe", "cliente@minimarket.cl", "Cliente1234", Rol.CLIENTE, null);
        usuario("Almacén La Esquina", "cliente2@minimarket.cl", "Cliente1234", Rol.CLIENTE, null);
    }

    private Usuario usuario(String nombre, String email, String pass, Rol rol, TipoOperario tipo) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(pass));
        u.setTelefono("+56900000000");
        u.setRol(rol);
        u.setTipoOperario(tipo);
        return usuarioRepo.save(u);
    }
}
