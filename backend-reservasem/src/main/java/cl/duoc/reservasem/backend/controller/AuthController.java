package cl.duoc.reservasem.backend.controller;

import cl.duoc.reservasem.backend.dto.AuthResponseDto;
import cl.duoc.reservasem.backend.dto.LoginRequestDto;
import cl.duoc.reservasem.backend.dto.RegisterRequestDto;
import cl.duoc.reservasem.backend.dto.UsuarioDto;
import cl.duoc.reservasem.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponseDto> register(@Valid @RequestBody RegisterRequestDto solicitud) {
        AuthResponseDto respuesta = authService.registrar(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDto solicitud) {
        try {
            return authService.autenticar(solicitud)
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("error", "Credenciales inválidas")));
        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/usuarios")
    public List<UsuarioDto> listarUsuarios() {
        return authService.listarUsuarios();
    }
}
