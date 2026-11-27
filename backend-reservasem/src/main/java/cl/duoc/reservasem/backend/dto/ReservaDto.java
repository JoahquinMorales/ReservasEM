package cl.duoc.reservasem.backend.dto;

public record ReservaDto(
        Long id,
        Integer canchaId,
        String nombreCancha,
        String fecha,
        String diaSemana,
        String bloqueHorario,
        String rutSolicitante,
        String nombreSolicitante,
        String correoSolicitante,
        String tipoInstitucion,
        String motivo,
        String estado,
        String motivoRechazo,
        String codigoPase,
        String folio,
        Integer cantidadAsistentes,
        String implementosSolicitados,
        String estadoAsistencia,
        String horaCheckIn
) {
}
