package cl.duoc.tacticaldev.client;

import cl.duoc.tacticaldev.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * Comunicación ENTRE microservicios: ms-operaciones no tiene la tabla de usuarios,
 * así que le pregunta a ms-usuarios por REST (GET /api/usuarios/{id}).
 */
@Component
public class UsuarioClient {

    private final RestClient http;

    public UsuarioClient(@Value("${usuarios.url}") String urlUsuarios) {
        this.http = RestClient.create(urlUsuarios);
    }

    /** Busca un usuario por id. Vacío si no existe (404). */
    public Optional<UsuarioDto> buscar(Long id) {
        try {
            return Optional.ofNullable(http.get().uri("/api/usuarios/{id}", id).retrieve().body(UsuarioDto.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (ResourceAccessException e) {
            throw sinServicio();
        }
    }

    /** Lista usuarios de un rol (CLIENTE, OPERARIO...). */
    public List<UsuarioDto> listar(String rol) {
        try {
            List<UsuarioDto> r = http.get().uri("/api/usuarios?rol={rol}", rol).retrieve()
                    .body(new ParameterizedTypeReference<List<UsuarioDto>>() {});
            return r == null ? List.of() : r;
        } catch (ResourceAccessException e) {
            throw sinServicio();
        }
    }

    private static ApiException sinServicio() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "El microservicio de usuarios no responde");
    }
}
