
package ma.youcode.covoiturage.service;

import ma.youcode.covoiturage.dto.TrajetRequestDTO;
import ma.youcode.covoiturage.dto.TrajetResponseDTO;
import ma.youcode.covoiturage.dto.TrajetSearchProjection;
import ma.youcode.covoiturage.dto.TrajetSearchRequestDTO;
import org.springframework.data.domain.Page;

import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TrajetService {

    TrajetResponseDTO creerTrajet(TrajetRequestDTO dto);

    TrajetResponseDTO trouverParId(Long id);

    List<TrajetResponseDTO> listerTrajets();

    void terminerTrajet(Long trajetId,Long conducteurId);

    void annulerTrajet(Long trajetId, Long conducteurId);

    Page<TrajetSearchProjection> rechercherTrajets(TrajetSearchRequestDTO dto, Pageable pageable);

    List<TrajetResponseDTO> trajetsDispo(Long capacity, String ville);
}
