
package ma.youcode.covoiturage.service;

import ma.youcode.covoiturage.dto.ConducteurRegisterRequestDTO;
import ma.youcode.covoiturage.dto.ConducteurResponseDTO;
import ma.youcode.covoiturage.dto.PassagerRegisterRequestDTO;
import ma.youcode.covoiturage.dto.PassagerResponseDTO;

public interface AuthService {

    ConducteurResponseDTO registerConducteur(ConducteurRegisterRequestDTO dto);

    PassagerResponseDTO registerPassager(PassagerRegisterRequestDTO dto);
}
