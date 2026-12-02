package cl.duoc.reservasem.backend.controller;

import cl.duoc.reservasem.backend.dto.CanchaDto;
import cl.duoc.reservasem.backend.entity.CanchaEntity;
import cl.duoc.reservasem.backend.repository.CanchaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/canchas")
public class CanchaController {

    private final CanchaRepository canchaRepository;

    public CanchaController(CanchaRepository canchaRepository) {
        this.canchaRepository = canchaRepository;
    }

    @GetMapping
    public List<CanchaDto> listarCanchas() {
        return canchaRepository.findAllByOrderByIdAsc()
                .stream()
                .map(this::aDto)
                .toList();
    }

    @PatchMapping("/{id}/mantencion")
    @Transactional
    public ResponseEntity<?> actualizarMantencion(
            @PathVariable Integer id,
            @RequestParam Boolean enMantencion,
            @RequestParam(required = false, defaultValue = "") String motivoMantencion) {

        CanchaEntity cancha = canchaRepository.findById(id).orElse(null);
        if (cancha == null) {
            return ResponseEntity.notFound().build();
        }

        String motivoLimpio = motivoMantencion == null ? "" : motivoMantencion.trim();
        if (Boolean.TRUE.equals(enMantencion) && motivoLimpio.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Debes indicar un motivo para poner la cancha en mantención."));
        }

        cancha.setEnMantencion(Boolean.TRUE.equals(enMantencion));
        cancha.setMotivoMantencion(Boolean.TRUE.equals(enMantencion) ? motivoLimpio : "");
        cancha.setFechaMantencion(LocalDateTime.now());

        CanchaEntity guardada = canchaRepository.save(cancha);
        return ResponseEntity.ok(aDto(guardada));
    }

    private CanchaDto aDto(CanchaEntity c) {
        return new CanchaDto(
                c.getId(),
                c.getNombre(),
                c.getTipo(),
                c.getUbicacion(),
                c.getCapacidad(),
                c.getEnMantencion(),
                c.getMotivoMantencion()
        );
    }
}