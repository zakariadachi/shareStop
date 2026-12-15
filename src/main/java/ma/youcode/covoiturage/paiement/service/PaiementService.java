package ma.youcode.covoiturage.paiement.service;

import ma.youcode.covoiturage.paiement.dto.request.PaiementRequest;
import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaiementService {

    PaiementResponse payer(PaiementRequest request);

    PaiementResponse trouverParId(Long id);

    Page<PaiementResponse> trouverMesPaiements(Pageable pageable);

    PaiementResponse rembourser(Long paiementId);
}
