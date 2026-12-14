package cl.duoc.tacticaldev.client;

import cl.duoc.tacticaldev.exception.ApiException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba la llamada REST de ms-operaciones a ms-usuarios con un servidor HTTP falso. */
class UsuarioClientTest {

    private HttpServer msUsuariosFalso;
    private UsuarioClient client;

    @BeforeEach
    void levantar() throws Exception {
        msUsuariosFalso = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        msUsuariosFalso.createContext("/api/usuarios", ex -> {
            String ruta = ex.getRequestURI().toString();
            String cuerpo;
            int codigo = 200;
            if (ruta.equals("/api/usuarios/3")) {
                cuerpo = "{\"id\":3,\"nombre\":\"Tomás Técnico\",\"email\":\"tecnico@tacticaldev.cl\",\"telefono\":null,"
                        + "\"rol\":\"OPERARIO\",\"tipoOperario\":\"TECNICO\",\"activo\":true}";
            } else if (ruta.startsWith("/api/usuarios?rol=CLIENTE")) {
                cuerpo = "[{\"id\":6,\"nombre\":\"Don Pepe\",\"email\":\"cliente@minimarket.cl\",\"rol\":\"CLIENTE\",\"activo\":true}]";
            } else {
                codigo = 404;
                cuerpo = "{\"mensaje\":\"Usuario no encontrado\"}";
            }
            byte[] b = cuerpo.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(codigo, b.length);
            ex.getResponseBody().write(b);
            ex.close();
        });
        msUsuariosFalso.start();
        client = new UsuarioClient("http://localhost:" + msUsuariosFalso.getAddress().getPort());
    }

    @AfterEach
    void bajar() {
        msUsuariosFalso.stop(0);
    }

    @Test
    void buscaUnOperarioPorId() {
        UsuarioDto u = client.buscar(3L).orElseThrow();
        assertEquals("Tomás Técnico", u.nombre());
        assertEquals("OPERARIO", u.rol());
        assertEquals("TECNICO", u.tipoOperario());
        assertTrue(u.activo());
    }

    @Test
    void usuarioInexistenteDevuelveVacio() {
        assertTrue(client.buscar(99L).isEmpty());
    }

    @Test
    void listaClientes() {
        assertEquals("cliente@minimarket.cl", client.listar("CLIENTE").get(0).email());
    }

    @Test
    void siMsUsuariosEstaCaidoResponde503() {
        msUsuariosFalso.stop(0);
        ApiException e = assertThrows(ApiException.class, () -> client.buscar(3L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, e.getStatus());
    }
}
