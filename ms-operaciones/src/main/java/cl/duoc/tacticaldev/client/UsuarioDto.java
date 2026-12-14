package cl.duoc.tacticaldev.client;

/** Lo que ms-operaciones necesita saber de un usuario (viene de ms-usuarios por REST). */
public record UsuarioDto(Long id, String nombre, String email, String rol, String tipoOperario, boolean activo) {}
