package cl.duoc.reservasem.backend.repository;

import cl.duoc.reservasem.backend.entity.ReservaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<ReservaEntity, Long> {

    Optional<ReservaEntity> findByFolioIgnoreCase(String folio);

    List<ReservaEntity> findAllByOrderByUpdatedAtDescIdDesc();

    List<ReservaEntity> findByCorreoSolicitanteIgnoreCaseOrderByUpdatedAtDescIdDesc(String correoSolicitante);

    List<ReservaEntity> findByRutSolicitanteIgnoreCaseOrderByUpdatedAtDescIdDesc(String rutSolicitante);

    List<ReservaEntity> findByEstadoIgnoreCaseOrderByUpdatedAtDescIdDesc(String estado);
}
