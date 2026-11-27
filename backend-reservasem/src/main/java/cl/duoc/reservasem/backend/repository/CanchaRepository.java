package cl.duoc.reservasem.backend.repository;

import cl.duoc.reservasem.backend.entity.CanchaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CanchaRepository extends JpaRepository<CanchaEntity, Integer> {
    List<CanchaEntity> findAllByOrderByIdAsc();
}
