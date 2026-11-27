package cl.duoc.reservasem.backend.service;

import cl.duoc.reservasem.backend.dto.AuthResponseDto;
import cl.duoc.reservasem.backend.dto.LoginRequestDto;
import cl.duoc.reservasem.backend.dto.RegisterRequestDto;
import cl.duoc.reservasem.backend.dto.UsuarioDto;
import cl.duoc.reservasem.backend.entity.UsuarioEntity;
import cl.duoc.reservasem.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthResponseDto registrar(RegisterRequestDto solicitud) {
        String correoNormalizado = solicitud.correo().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new IllegalStateException("El correo '" + correoNormalizado + "' ya se encuentra registrado.");
        }

        String rolNormalizado = normalizarRol(solicitud.rol());
        String tipoNormalizado = (solicitud.tipoSolicitante() == null || solicitud.tipoSolicitante().isBlank())
                ? ("ADMIN".equals(rolNormalizado) ? "Oficial Escuela Militar" : "Cadete Escuela Militar")
                : solicitud.tipoSolicitante().trim();

        String hashBcrypt = passwordEncoder.encode(solicitud.contrasena());
        UsuarioEntity nuevo = new UsuarioEntity(
                correoNormalizado,
                hashBcrypt,
                solicitud.nombre().trim(),
                rolNormalizado,
                tipoNormalizado,
                "APROBADO"
        );
        UsuarioEntity guardado = usuarioRepository.save(nuevo);

        return new AuthResponseDto(
                generarToken(),
                aDto(guardado),
                "Cuenta registrada exitosamente en la base de datos central."
        );
    }

    @Transactional
    public Optional<AuthResponseDto> autenticar(LoginRequestDto solicitud) {
        String correoNormalizado = solicitud.correo().trim().toLowerCase(Locale.ROOT);
        UsuarioEntity usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado).orElse(null);
        if (usuario == null) {
            return Optional.empty();
        }

        if (!verificarYActualizarClaveSiLegacy(usuario, solicitud.contrasena())) {
            return Optional.empty();
        }

        if ("RECHAZADO".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            throw new SecurityException("Cuenta rechazada por Jefatura de Deportes.");
        }

        return Optional.of(new AuthResponseDto(
                generarToken(),
                aDto(usuario),
                "Autenticación exitosa en servidor ReservasEM"
        ));
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listarUsuarios() {
        return usuarioRepository.findAllByOrderByIdAsc()
                .stream()
                .map(this::aDto)
                .toList();
    }

    public boolean esHashBcrypt(String valor) {
        return valor != null && (valor.startsWith("$2a$") || valor.startsWith("$2b$") || valor.startsWith("$2y$"));
    }

    private boolean verificarYActualizarClaveSiLegacy(UsuarioEntity usuario, String clavePlana) {
        String almacenada = usuario.getContrasena();
        if (almacenada == null || clavePlana == null) {
            return false;
        }
        if (esHashBcrypt(almacenada)) {
            return passwordEncoder.matches(clavePlana, almacenada);
        }
        // Compatibilidad con registros heredados en BD local antes de habilitar BCrypt
        if (almacenada.equals(clavePlana)) {
            usuario.setContrasena(passwordEncoder.encode(clavePlana));
            usuarioRepository.save(usuario);
            return true;
        }
        return false;
    }

    private String normalizarRol(String rol) {
        if (rol != null && "ADMIN".equalsIgnoreCase(rol.trim())) {
            return "ADMIN";
        }
        return "USUARIO";
    }

    private String generarToken() {
        return "em-token-" + UUID.randomUUID();
    }

    private UsuarioDto aDto(UsuarioEntity usuario) {
        return new UsuarioDto(
                usuario.getId(),
                usuario.getCorreo(),
                usuario.getNombre(),
                usuario.getRol(),
                usuario.getTipoSolicitante(),
                usuario.getEstadoCuenta()
        );
    }
}
