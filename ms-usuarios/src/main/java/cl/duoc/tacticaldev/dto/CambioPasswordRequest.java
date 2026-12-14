package cl.duoc.tacticaldev.dto;

import jakarta.validation.constraints.NotBlank;

public record CambioPasswordRequest(
        @NotBlank(message = "Ingrese su contraseña actual") String actual,
        @NotBlank(message = "Ingrese la nueva contraseña") String nueva
) {}
