package cl.duoc.tacticaldev.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * La primera versión creó la columna usuarios.rol como ENUM('CLIENTE','OPERARIO','SUPERVISOR').
 * Hibernate (ddl-auto: update) no modifica columnas existentes, así que se cambia a VARCHAR
 * al arrancar para aceptar el nuevo rol ADMINISTRADOR. Si ya es VARCHAR, no cambia nada.
 */
@Component
@Order(0)
public class MigracionRoles implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracionRoles.class);
    private final JdbcTemplate jdbc;

    public MigracionRoles(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        try {
            jdbc.execute("ALTER TABLE usuarios MODIFY rol VARCHAR(20) NOT NULL");
            log.info("Columna usuarios.rol lista como VARCHAR(20)");
        } catch (Exception e) {
            // Por ejemplo, si la tabla todavía no existe o la base no lo permite: no detiene el backend.
            log.warn("No se pudo ajustar usuarios.rol: {}", e.getMessage());
        }
    }
}
