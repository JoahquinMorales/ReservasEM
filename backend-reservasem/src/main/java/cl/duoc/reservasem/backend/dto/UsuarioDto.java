package cl.duoc.reservasem.backend.dto;

public record UsuarioDto(
        Long id,
        String correo,
        String nombre,
        String rol,
        String tipoSolicitante,
        String estadoCuenta
) {
}
