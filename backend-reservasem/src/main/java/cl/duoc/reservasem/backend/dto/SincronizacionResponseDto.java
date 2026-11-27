package cl.duoc.reservasem.backend.dto;

public record SincronizacionResponseDto(
        String servidor,
        String mensaje,
        int reservasProcesadas,
        long timestamp
) {
}
