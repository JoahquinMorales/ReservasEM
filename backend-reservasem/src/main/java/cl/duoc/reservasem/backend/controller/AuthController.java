package cl.duoc.reservasem.backend.controller;

import cl.duoc.reservasem.backend.dto.ActualizarPerfilRequestDto;
import cl.duoc.reservasem.backend.dto.AuthResponseDto;
import cl.duoc.reservasem.backend.dto.LoginRequestDto;
import cl.duoc.reservasem.backend.dto.RecuperarContrasenaRequestDto;
import cl.duoc.reservasem.backend.dto.RegisterRequestDto;
import cl.duoc.reservasem.backend.dto.UsuarioDto;
import cl.duoc.reservasem.backend.entity.HistorialUsuarioEntity;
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

    @PostMapping("/recuperar")
    public ResponseEntity<?> recuperarContrasena(@Valid @RequestBody RecuperarContrasenaRequestDto solicitud) {
        try {
            UsuarioDto actualizado = authService.recuperarContrasena(
                    solicitud.correo(),
                    solicitud.nuevaContrasena()
            );
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Contraseña restablecida exitosamente en el servidor central.",
                    "usuario", actualizado
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
        }
    }

    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(@Valid @RequestBody ActualizarPerfilRequestDto solicitud) {
        try {
            UsuarioDto actualizado = authService.actualizarPerfil(
                    solicitud.correo(),
                    solicitud.nombre(),
                    solicitud.tipoSolicitante(),
                    solicitud.nuevaContrasena()
            );
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/usuarios")
    public List<UsuarioDto> listarUsuarios() {
        return authService.listarUsuarios();
    }

    @PatchMapping("/usuarios/{id}/estado")
    public ResponseEntity<?> cambiarEstadoUsuario(
            @PathVariable Long id,
            @RequestParam String estadoCuenta,
            @RequestParam(defaultValue = "admin") String actualizadoPor) {
        try {
            return ResponseEntity.ok(authService.actualizarEstadoCuenta(id, estadoCuenta, actualizadoPor));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/usuarios/{id}/historial")
    public List<HistorialUsuarioEntity> listarHistorialUsuario(@PathVariable Long id) {
        return authService.listarHistorialUsuario(id);
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> eliminarUsuario(
            @PathVariable Long id,
            @RequestParam(defaultValue = "admin") String eliminadoPor) {
        authService.eliminarUsuario(id, eliminadoPor);
        return ResponseEntity.noContent().build();
    }
}