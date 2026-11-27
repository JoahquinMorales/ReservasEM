package cl.duoc.reservasem.backend.dto;

public record AuthResponseDto(
        String token,
        UsuarioDto usuario,
        String mensaje
) {
}
