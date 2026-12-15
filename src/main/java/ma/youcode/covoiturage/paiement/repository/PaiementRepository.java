package ma.youcode.covoiturage.paiement.repository;

import ma.youcode.covoiturage.paiement.entity.Paiement;
import ma.youcode.covoiturage.paiement.enums.StatutPaiement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    boolean existsByReservationIdAndStatut(
            Long reservationId,
            StatutPaiement statut
    );

    Optional<Paiement> findByReservationId(Long reservationId);

    Page<Paiement> findAllByReservationIdIn(List<Long> reservationIds, Pageable pageable);
}
