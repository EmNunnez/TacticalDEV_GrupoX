package cl.duoc.tacticaldev.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Recuperación de contraseña: el usuario demuestra su identidad con el correo
 * y el teléfono registrados, y define una nueva contraseña.
 */
public record RecuperarPasswordRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo inválido")
        String email,
        @NotBlank(message = "El teléfono es obligatorio")
        String telefono,
        @NotBlank(message = "La nueva contraseña es obligatoria")
        String nuevaPassword
) {}
