package cl.duoc.reservasem.backend.dto;

public record CanchaDto(
        Integer id,
        String nombre,
        String tipo,
        String ubicacion,
        Integer capacidad,
        Boolean enMantencion,
        String motivoMantencion
) {
}
