package cl.duoc.reservasem.backend.service;

import cl.duoc.reservasem.backend.dto.ActualizarEstadoReservaDto;
import cl.duoc.reservasem.backend.dto.ReservaDto;
import cl.duoc.reservasem.backend.dto.SincronizacionResponseDto;
import cl.duoc.reservasem.backend.entity.CanchaEntity;
import cl.duoc.reservasem.backend.entity.ReservaEntity;
import cl.duoc.reservasem.backend.repository.CanchaRepository;
import cl.duoc.reservasem.backend.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class ReservaService {

    private static final Set<String> ESTADOS_VALIDOS = Set.of("PENDIENTE", "APROBADA", "RECHAZADA");

    private final ReservaRepository reservaRepository;
    private final CanchaRepository canchaRepository;

    public ReservaService(ReservaRepository reservaRepository, CanchaRepository canchaRepository) {
        this.reservaRepository = reservaRepository;
        this.canchaRepository = canchaRepository;
    }

    @Transactional(readOnly = true)
    public List<ReservaDto> listarReservas(String correo, String rut, String estado) {
        List<ReservaEntity> entidades;
        if (correo != null && !correo.isBlank()) {
            entidades = reservaRepository.findByCorreoSolicitanteIgnoreCaseOrderByUpdatedAtDescIdDesc(correo.trim());
        } else if (rut != null && !rut.isBlank()) {
            entidades = reservaRepository.findByRutSolicitanteIgnoreCaseOrderByUpdatedAtDescIdDesc(rut.trim());
        } else if (estado != null && !estado.isBlank()) {
            entidades = reservaRepository.findByEstadoIgnoreCaseOrderByUpdatedAtDescIdDesc(estado.trim());
        } else {
            entidades = reservaRepository.findAllByOrderByUpdatedAtDescIdDesc();
        }

        return entidades.stream()
                .filter(e -> correo == null || correo.isBlank() || e.getCorreoSolicitante().equalsIgnoreCase(correo.trim()))
                .filter(e -> rut == null || rut.isBlank() || e.getRutSolicitante().equalsIgnoreCase(rut.trim()))
                .filter(e -> estado == null || estado.isBlank() || e.getEstado().equalsIgnoreCase(estado.trim()))
                .map(this::aDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReservaDto obtenerPorFolio(String folio) {
        ReservaEntity entity = reservaRepository.findByFolioIgnoreCase(folio.trim())
                .orElseThrow(() -> new NoSuchElementException("No existe reserva con folio: " + folio));
        return aDto(entity);
    }

    @Transactional
    public ReservaDto upsertReserva(ReservaDto dto, boolean preservarEstadoResuelto) {
        String folioNormalizado = normalizarFolio(dto.folio());
        ReservaEntity entity = reservaRepository.findByFolioIgnoreCase(folioNormalizado)
                .orElseGet(ReservaEntity::new);

        boolean esNueva = entity.getId() == null;
        entity.setFolio(folioNormalizado);

        int canchaId = dto.canchaId() != null ? dto.canchaId() : 1;
        entity.setCanchaId(canchaId);
        entity.setNombreCancha(resolverNombreCancha(canchaId, dto.nombreCancha()));
        entity.setFecha(safe(dto.fecha()));
        entity.setDiaSemana(safe(dto.diaSemana()));
        entity.setBloqueHorario(safe(dto.bloqueHorario()).isBlank() ? "08:00 - 09:30" : dto.bloqueHorario().trim());
        entity.setRutSolicitante(safe(dto.rutSolicitante()));
        entity.setNombreSolicitante(safe(dto.nombreSolicitante()).isBlank() ? "Solicitante EM" : dto.nombreSolicitante().trim());
        entity.setCorreoSolicitante(safe(dto.correoSolicitante()).isBlank() ? "cadete@escuelamilitar.cl" : dto.correoSolicitante().trim().toLowerCase(Locale.ROOT));
        entity.setTipoInstitucion(safe(dto.tipoInstitucion()).isBlank() ? "Cadete Escuela Militar" : dto.tipoInstitucion().trim());
        entity.setMotivo(safe(dto.motivo()).isBlank() ? "Actividad Deportiva" : dto.motivo().trim());
        entity.setCantidadAsistentes(dto.cantidadAsistentes() != null && dto.cantidadAsistentes() > 0 ? dto.cantidadAsistentes() : 1);
        entity.setImplementosSolicitados(safe(dto.implementosSolicitados()));
        entity.setEstadoAsistencia(safe(dto.estadoAsistencia()).isBlank() ? "PENDIENTE" : dto.estadoAsistencia().trim().toUpperCase(Locale.ROOT));
        entity.setHoraCheckIn(safe(dto.horaCheckIn()));

        String codigoPase = safe(dto.codigoPase());
        if (codigoPase.isBlank()) {
            codigoPase = "EM-PASE-" + folioNormalizado.replace("FOLIO-EM-", "");
        }
        entity.setCodigoPase(codigoPase);

        String estadoEntrante = normalizarEstado(dto.estado());
        if (esNueva) {
            entity.setEstado(estadoEntrante);
            entity.setMotivoRechazo(safe(dto.motivoRechazo()));
        } else {
            // Evita que un dispositivo con copia local desactualizada (PENDIENTE) revierta
            // una decisión ya tomada por el Administrador (APROBADA / RECHAZADA) en la BD central.
            boolean yaResueltaEnServidor = "APROBADA".equals(entity.getEstado()) || "RECHAZADA".equals(entity.getEstado());
            if (!(preservarEstadoResuelto && yaResueltaEnServidor && "PENDIENTE".equals(estadoEntrante))) {
                entity.setEstado(estadoEntrante);
                if ("APROBADA".equals(estadoEntrante)) {
                    entity.setMotivoRechazo("");
                } else if (dto.motivoRechazo() != null && !dto.motivoRechazo().isBlank()) {
                    entity.setMotivoRechazo(dto.motivoRechazo().trim());
                }
            }
        }

        ReservaEntity guardada = reservaRepository.save(entity);
        return aDto(guardada);
    }

    @Transactional
    public SincronizacionResponseDto sincronizarLote(List<ReservaDto> reservas) {
        if (reservas == null || reservas.isEmpty()) {
            return new SincronizacionResponseDto(
                    "ReservasEM Spring Boot v1.0",
                    "Sincronización completada (sin registros nuevos por enviar).",
                    0,
                    System.currentTimeMillis()
            );
        }

        int procesadas = 0;
        for (ReservaDto dto : reservas) {
            upsertReserva(dto, true);
            procesadas++;
        }

        return new SincronizacionResponseDto(
                "ReservasEM Spring Boot v1.0",
                "Sincronización bidireccional exitosa con base de datos central.",
                procesadas,
                System.currentTimeMillis()
        );
    }

    @Transactional
    public void eliminarPorFolio(String folio) {
        ReservaEntity entity = reservaRepository.findByFolioIgnoreCase(folio.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe reserva con folio: " + folio));
        reservaRepository.delete(entity);
    }

    @Transactional
    public ReservaDto actualizarEstado(String folio, ActualizarEstadoReservaDto request) {
        String nuevoEstado = request.estado() != null ? request.estado().trim().toUpperCase(Locale.ROOT) : "";
        if (!ESTADOS_VALIDOS.contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado inválido: '" + request.estado() + "'. Valores permitidos: PENDIENTE, APROBADA, RECHAZADA.");
        }

        ReservaEntity entity = reservaRepository.findByFolioIgnoreCase(folio.trim())
                .orElseThrow(() -> new NoSuchElementException("Reserva no encontrada para el folio: " + folio));

        entity.setEstado(nuevoEstado);
        if ("APROBADA".equals(nuevoEstado)) {
            entity.setMotivoRechazo("");
        } else if (request.observacion() != null) {
            entity.setMotivoRechazo(request.observacion().trim());
        }

        ReservaEntity guardada = reservaRepository.save(entity);
        return aDto(guardada);
    }

    private String resolverNombreCancha(int canchaId, String nombreDto) {
        if (nombreDto != null && !nombreDto.isBlank()) {
            return nombreDto.trim();
        }
        return canchaRepository.findById(canchaId)
                .map(CanchaEntity::getNombre)
                .orElse("Recinto Deportivo #" + canchaId);
    }

    private String normalizarFolio(String folio) {
        if (folio != null && !folio.isBlank()) {
            return folio.trim().toUpperCase(Locale.ROOT);
        }
        return "FOLIO-EM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String normalizarEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return "PENDIENTE";
        }
        String upper = estado.trim().toUpperCase(Locale.ROOT);
        if ("CONFIRMADA".equals(upper)) {
            return "APROBADA";
        }
        return ESTADOS_VALIDOS.contains(upper) ? upper : "PENDIENTE";
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public ReservaDto aDto(ReservaEntity e) {
        return new ReservaDto(
                e.getId(),
                e.getCanchaId(),
                e.getNombreCancha(),
                e.getFecha(),
                e.getDiaSemana(),
                e.getBloqueHorario(),
                e.getRutSolicitante(),
                e.getNombreSolicitante(),
                e.getCorreoSolicitante(),
                e.getTipoInstitucion(),
                e.getMotivo(),
                e.getEstado(),
                e.getMotivoRechazo(),
                e.getCodigoPase(),
                e.getFolio(),
                e.getCantidadAsistentes(),
                e.getImplementosSolicitados(),
                e.getEstadoAsistencia(),
                e.getHoraCheckIn()
        );
    }
}
