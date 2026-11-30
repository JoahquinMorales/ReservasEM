package cl.duoc.reservasem.backend.controller;

import cl.duoc.reservasem.backend.dto.ActualizarEstadoReservaDto;
import cl.duoc.reservasem.backend.dto.ReservaDto;
import cl.duoc.reservasem.backend.dto.SincronizacionResponseDto;
import cl.duoc.reservasem.backend.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    /**
     * Lista reservas desde la BD central con filtros opcionales por correo, rut o estado.
     */
    @GetMapping
    public List<ReservaDto> listarReservas(
            @RequestParam(required = false) String correo,
            @RequestParam(required = false) String rut,
            @RequestParam(required = false) String estado
    ) {
        return reservaService.listarReservas(correo, rut, estado);
    }

    /**
     * Endpoint compatible con consultas directas por correo en el path.
     */
    @GetMapping("/usuario/{correo}")
    public List<ReservaDto> listarReservasPorUsuario(@PathVariable String correo) {
        return reservaService.listarReservas(correo, null, null);
    }

    @GetMapping("/{folio}")
    public ReservaDto obtenerReservaPorFolio(@PathVariable String folio) {
        return reservaService.obtenerPorFolio(folio);
    }

    /**
     * Crea o actualiza (upsert por folio) una reserva individual.
     */
    @PostMapping
    public ResponseEntity<ReservaDto> crearOActualizarReserva(@RequestBody ReservaDto solicitud) {
        ReservaDto guardada = reservaService.upsertReserva(solicitud, false);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardada);
    }

    /**
     * Sincronización por lote (upsert por folio sin duplicados).
     */
    @PostMapping("/sincronizar")
    public ResponseEntity<SincronizacionResponseDto> sincronizarReservas(@RequestBody List<ReservaDto> reservas) {
        return ResponseEntity.ok(reservaService.sincronizarLote(reservas));
    }

    /**
     * Permite al Administrador actualizar el estado (PENDIENTE, APROBADA, RECHAZADA) y observación.
     */
    @PatchMapping("/{folio}/estado")
    public ResponseEntity<ReservaDto> actualizarEstadoPatch(
            @PathVariable String folio,
            @Valid @RequestBody ActualizarEstadoReservaDto request
    ) {
        return ResponseEntity.ok(reservaService.actualizarEstado(folio, request));
    }

    /**
     * Alias PUT para clientes/proxies que no habilitan PATCH.
     */
    @PutMapping("/{folio}/estado")
    public ResponseEntity<ReservaDto> actualizarEstadoPut(
            @PathVariable String folio,
            @Valid @RequestBody ActualizarEstadoReservaDto request
    ) {
        return ResponseEntity.ok(reservaService.actualizarEstado(folio, request));
    }

    @DeleteMapping("/{folio}")
    public ResponseEntity<Void> eliminarReservaPorFolio(@PathVariable String folio) {
        reservaService.eliminarPorFolio(folio);
        return ResponseEntity.noContent().build();
    }
    }

