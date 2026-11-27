package cl.duoc.reservasem.backend.controller;

import cl.duoc.reservasem.backend.dto.CanchaDto;
import cl.duoc.reservasem.backend.repository.CanchaRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
                .map(c -> new CanchaDto(
                        c.getId(),
                        c.getNombre(),
                        c.getTipo(),
                        c.getUbicacion(),
                        c.getCapacidad(),
                        c.getEnMantencion(),
                        c.getMotivoMantencion()
                ))
                .toList();
    }
}
