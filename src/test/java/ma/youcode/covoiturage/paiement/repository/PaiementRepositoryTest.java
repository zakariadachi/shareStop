package ma.youcode.covoiturage.paiement.repository;

import ma.youcode.covoiturage.paiement.entity.Paiement;
import ma.youcode.covoiturage.paiement.enums.ModePaiement;
import ma.youcode.covoiturage.paiement.enums.StatutPaiement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class PaiementRepositoryTest {

    @Autowired
    private PaiementRepository paiementRepository;

    private Paiement creerPaiement(Long reservationId, BigDecimal montant, ModePaiement mode, StatutPaiement statut) {
        return Paiement.builder()
                .reservationId(reservationId)
                .montant(montant)
                .mode(mode)
                .statut(statut)
                .datePaiement(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Sauvegarde et recherche d'un paiement par reservationId")
    void findByReservationId_RetournePaiement() {
        Paiement saved = paiementRepository.save(
                creerPaiement(100L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE)
        );

        Optional<Paiement> found = paiementRepository.findByReservationId(100L);

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getMontant()).isEqualByComparingTo("50.00");
        assertThat(found.get().getStatut()).isEqualTo(StatutPaiement.PAYE);
    }

    @Test
    @DisplayName("existsByReservationIdAndStatut vérifie le statut exact")
    void existsByReservationIdAndStatut_VerifieStatut() {
        paiementRepository.save(
                creerPaiement(200L, new BigDecimal("120.00"), ModePaiement.ESPECES, StatutPaiement.PAYE)
        );

        assertThat(paiementRepository.existsByReservationIdAndStatut(200L, StatutPaiement.PAYE)).isTrue();
        assertThat(paiementRepository.existsByReservationIdAndStatut(200L, StatutPaiement.REMBOURSE)).isFalse();
        assertThat(paiementRepository.existsByReservationIdAndStatut(999L, StatutPaiement.PAYE)).isFalse();
    }

    @Test
    @DisplayName("findAllByReservationIdIn retourne les paiements filtrés et paginés")
    void findAllByReservationIdIn_RetournePageFiltree() {
        paiementRepository.save(creerPaiement(1L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE));
        paiementRepository.save(creerPaiement(2L, new BigDecimal("80.00"), ModePaiement.ESPECES, StatutPaiement.REMBOURSE));
        paiementRepository.save(creerPaiement(3L, new BigDecimal("100.00"), ModePaiement.CARTE, StatutPaiement.PAYE));

        Page<Paiement> page = paiementRepository.findAllByReservationIdIn(List.of(1L, 2L), PageRequest.of(0, 1));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Contrainte d'unicité sur reservation_id empêche un doublon en base")
    void uniqueReservationId_ThrowsDataIntegrityViolation() {
        paiementRepository.saveAndFlush(
                creerPaiement(300L, new BigDecimal("75.00"), ModePaiement.CARTE, StatutPaiement.PAYE)
        );

        Paiement doublon = creerPaiement(300L, new BigDecimal("75.00"), ModePaiement.ESPECES, StatutPaiement.PAYE);

        assertThatThrownBy(() -> paiementRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
