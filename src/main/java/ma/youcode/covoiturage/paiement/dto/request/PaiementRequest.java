package ma.youcode.covoiturage.paiement.dto.request;

import jakarta.validation.constraints.NotNull;
import ma.youcode.covoiturage.paiement.enums.ModePaiement;

public record PaiementRequest(

        @NotNull(message = "L'identifiant de la réservation est obligatoire")
        Long reservationId,

        @NotNull(message = "Le mode de paiement est obligatoire")
        ModePaiement mode

) {
}