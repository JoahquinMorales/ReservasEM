package cl.duoc.reservasem.backend.service;

import cl.duoc.reservasem.backend.dto.AuthResponseDto;
import cl.duoc.reservasem.backend.dto.LoginRequestDto;
import cl.duoc.reservasem.backend.dto.RegisterRequestDto;
import cl.duoc.reservasem.backend.dto.UsuarioDto;
import cl.duoc.reservasem.backend.entity.HistorialUsuarioEntity;
import cl.duoc.reservasem.backend.entity.UsuarioEntity;
import cl.duoc.reservasem.backend.repository.HistorialUsuarioRepository;
import cl.duoc.reservasem.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final HistorialUsuarioRepository historialUsuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository,
                       HistorialUsuarioRepository historialUsuarioRepository,
                       PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.historialUsuarioRepository = historialUsuarioRepository;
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

        LocalDateTime ahora = LocalDateTime.now();
        String estadoInicial = "APROBADO";
        String hashBcrypt = passwordEncoder.encode(solicitud.contrasena());

        UsuarioEntity nuevo = new UsuarioEntity(
                correoNormalizado,
                hashBcrypt,
                solicitud.nombre().trim(),
                rolNormalizado,
                tipoNormalizado,
                estadoInicial
        );
        nuevo.setFechaActualizacionEstado(ahora);
        nuevo.setActualizadoPor("REGISTRO_APP");

        UsuarioEntity guardado = usuarioRepository.save(nuevo);

        historialUsuarioRepository.save(new HistorialUsuarioEntity(
                guardado.getId(),
                guardado.getCorreo(),
                estadoInicial,
                ahora,
                "REGISTRO_APP"
        ));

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

    @Transactional
    public UsuarioDto actualizarEstadoCuenta(Long idUsuario, String nuevoEstado, String actualizadoPor) {
        String estadoNormalizado = nuevoEstado == null ? "" : nuevoEstado.trim().toUpperCase(Locale.ROOT);
        if (!List.of("PENDIENTE", "APROBADO", "RECHAZADO").contains(estadoNormalizado)) {
            throw new IllegalArgumentException("Estado no válido: " + nuevoEstado);
        }

        UsuarioEntity usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + idUsuario));

        LocalDateTime ahora = LocalDateTime.now();
        usuario.setEstadoCuenta(estadoNormalizado);
        usuario.setFechaActualizacionEstado(ahora);
        usuario.setActualizadoPor(actualizadoPor);

        UsuarioEntity guardado = usuarioRepository.save(usuario);

        historialUsuarioRepository.save(new HistorialUsuarioEntity(
                guardado.getId(),
                guardado.getCorreo(),
                estadoNormalizado,
                ahora,
                actualizadoPor
        ));

        return aDto(guardado);
    }

    @Transactional(readOnly = true)
    public List<HistorialUsuarioEntity> listarHistorialUsuario(Long idUsuario) {
        return historialUsuarioRepository.findByIdUsuarioOrderByFechaActualizacionDesc(idUsuario);
    }

    @Transactional
    public void eliminarUsuario(Long idUsuario, String eliminadoPor) {
        UsuarioEntity usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + idUsuario));

        LocalDateTime ahora = LocalDateTime.now();
        historialUsuarioRepository.save(new HistorialUsuarioEntity(
                usuario.getId(),
                usuario.getCorreo(),
                "ELIMINADO",
                ahora,
                eliminadoPor
        ));

        usuarioRepository.delete(usuario);
    }

    @Transactional
    public UsuarioDto recuperarContrasena(String correo, String nuevaContrasena) {
        String correoNormalizado = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        UsuarioEntity usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado)
                .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta registrada con el correo " + correoNormalizado));

        if ("RECHAZADO".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            throw new SecurityException("La cuenta se encuentra rechazada por Jefatura de Deportes.");
        }

        LocalDateTime ahora = LocalDateTime.now();
        usuario.setContrasena(passwordEncoder.encode(nuevaContrasena));
        usuario.setFechaActualizacionEstado(ahora);
        usuario.setActualizadoPor("RECUPERACION_APP");

        UsuarioEntity guardado = usuarioRepository.save(usuario);
        historialUsuarioRepository.save(new HistorialUsuarioEntity(
                guardado.getId(),
                guardado.getCorreo(),
                "RECUPERACION_CLAVE",
                ahora,
                "RECUPERACION_APP"
        ));
        return aDto(guardado);
    }

    @Transactional
    public UsuarioDto actualizarPerfil(String correo, String nuevoNombre, String nuevoTipoSolicitante, String nuevaContrasena) {
        String correoNormalizado = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        UsuarioEntity usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + correoNormalizado));

        LocalDateTime ahora = LocalDateTime.now();
        usuario.setNombre(nuevoNombre.trim());
        usuario.setTipoSolicitante(nuevoTipoSolicitante.trim());
        if (nuevaContrasena != null && !nuevaContrasena.isBlank()) {
            if (nuevaContrasena.trim().length() < 5) {
                throw new IllegalArgumentException("La nueva contraseña debe tener al menos 5 caracteres.");
            }
            usuario.setContrasena(passwordEncoder.encode(nuevaContrasena.trim()));
        }
        usuario.setFechaActualizacionEstado(ahora);
        usuario.setActualizadoPor("PERFIL_APP");

        UsuarioEntity guardado = usuarioRepository.save(usuario);
        historialUsuarioRepository.save(new HistorialUsuarioEntity(
                guardado.getId(),
                guardado.getCorreo(),
                "PERFIL_ACTUALIZADO",
                ahora,
                "PERFIL_APP"
        ));
        return aDto(guardado);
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
        if (almacenada.equals(clavePlana)) {
            usuario.setContrasena(passwordEncoder.encode(clavePlana));
            usuarioRepository.save(usuario);
            return true;
        }
        return false;
    }

    private String normalizarRol(String rol) {
        if (rol == null) {
            return "CADETE";
        }
        String r = rol.trim().toUpperCase(Locale.ROOT);
        return switch (r) {
            case "ADMIN" -> "ADMIN";
            case "INSTRUCTOR", "PROFESOR" -> "INSTRUCTOR";
            case "EXTERNO", "CONVENIO" -> "EXTERNO";
            case "CADETE", "USUARIO" -> "CADETE";
            default -> "CADETE";
        };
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