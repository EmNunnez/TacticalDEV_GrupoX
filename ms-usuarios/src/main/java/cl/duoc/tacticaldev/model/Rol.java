package cl.duoc.tacticaldev.model;

/** Los 4 roles del sistema, cada uno con privilegios distintos. */
public enum Rol {
    CLIENTE,        // Dueño/encargado del punto de venta: crea solicitudes
    OPERARIO,       // Técnico, vendedor o transportista: realiza visitas en terreno
    SUPERVISOR,     // Asigna solicitudes, valida visitas y programa revisiones
    ADMINISTRADOR   // Administra usuarios, puntos de venta y equipos (datos maestros)
}
