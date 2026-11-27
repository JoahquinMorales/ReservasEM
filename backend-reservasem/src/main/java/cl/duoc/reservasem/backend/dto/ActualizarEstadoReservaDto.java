package cl.duoc.reservasem.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record ActualizarEstadoReservaDto(
        @NotBlank(message = "El estado es obligatorio (PENDIENTE, APROBADA o RECHAZADA)")
        String estado,
        String observacion
) {
}
