package cl.duoc.tacticaldev.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.*;

/** Todas las respuestas de error deben llegar a la app como {"mensaje": "..."}. */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void apiExceptionConservaSuCodigoYMensaje() {
        var r = handler.handleApi(new ApiException(HttpStatus.CONFLICT, "Duplicado"));
        assertEquals(409, r.getStatusCode().value());
        assertEquals("Duplicado", r.getBody().get("mensaje"));
    }

    @Test
    void erroresDeValidacionSeUnenEnUnSoloMensaje() throws Exception {
        var binding = new BeanPropertyBindingResult(new Object(), "req");
        binding.addError(new org.springframework.validation.FieldError("req", "email", "Formato de correo inválido"));
        binding.addError(new org.springframework.validation.FieldError("req", "nombre", "El nombre es obligatorio"));
        var metodo = GlobalExceptionHandlerTest.class.getDeclaredMethod("apiExceptionConservaSuCodigoYMensaje");
        var ex = new MethodArgumentNotValidException(new MethodParameter(metodo, -1), binding);
        var r = handler.handleValidation(ex);
        assertEquals(400, r.getStatusCode().value());
        assertEquals("Formato de correo inválido. El nombre es obligatorio", r.getBody().get("mensaje"));
    }

    @Test
    void jsonMalFormadoDa400() {
        var ex = new HttpMessageNotReadableException("json roto",
                new ServletServerHttpRequest(new MockHttpServletRequest()));
        var r = handler.handleBody(ex);
        assertEquals(400, r.getStatusCode().value());
        assertEquals("Cuerpo de la petición inválido", r.getBody().get("mensaje"));
    }

    @Test
    void cualquierOtroErrorDa500ConMensajeControlado() {
        var r = handler.handleGeneric(new IllegalStateException("BD caída"));
        assertEquals(500, r.getStatusCode().value());
        assertEquals("Error interno: BD caída", r.getBody().get("mensaje"));
    }
}
