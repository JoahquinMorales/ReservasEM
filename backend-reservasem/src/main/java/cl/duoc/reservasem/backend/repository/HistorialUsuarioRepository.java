package cl.duoc.reservasem.backend.repository;

import cl.duoc.reservasem.backend.entity.HistorialUsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HistorialUsuarioRepository extends JpaRepository<HistorialUsuarioEntity, Long> {
    List<HistorialUsuarioEntity> findByIdUsuarioOrderByFechaActualizacionDesc(Long idUsuario);
}