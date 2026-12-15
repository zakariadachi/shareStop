package ma.youcode.covoiturage.paiement.entity;

import jakarta.persistence.*;
import lombok.*;
import ma.youcode.covoiturage.paiement.enums.ModePaiement;
import ma.youcode.covoiturage.paiement.enums.StatutPaiement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "paiements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_paiement_reservation",
                        columnNames = "reservation_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Paiement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_id", nullable = false)
    private Long reservationId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModePaiement mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPaiement statut;

    @Column(nullable = false)
    private LocalDateTime datePaiement;

    private LocalDateTime dateRemboursement;
}