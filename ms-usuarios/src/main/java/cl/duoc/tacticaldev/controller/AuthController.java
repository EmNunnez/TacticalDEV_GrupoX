package cl.duoc.tacticaldev.controller;

import cl.duoc.tacticaldev.dto.LoginRequest;
import cl.duoc.tacticaldev.dto.MensajeResponse;
import cl.duoc.tacticaldev.dto.RecuperarPasswordRequest;
import cl.duoc.tacticaldev.dto.UsuarioRequest;
import cl.duoc.tacticaldev.dto.UsuarioResponse;
import cl.duoc.tacticaldev.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Endpoints públicos: inicio de sesión, registro y recuperación de contraseña. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest req) {
        return service.login(req);
    }

    /** Auto-registro desde la app: siempre crea un CLIENTE. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registro(@Valid @RequestBody UsuarioRequest req) {
        return service.registrarCliente(req);
    }

    /** Recupera la contraseña verificando correo + teléfono registrados. */
    @PostMapping("/recuperar")
    public MensajeResponse recuperar(@Valid @RequestBody RecuperarPasswordRequest req) {
        service.recuperarPassword(req);
        return new MensajeResponse("Contraseña actualizada. Ya puede iniciar sesión");
    }
}
