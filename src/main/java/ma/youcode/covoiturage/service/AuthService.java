package ma.youcode.covoiturage.service;

import ma.youcode.covoiturage.dto.*;

public interface AuthService {

    ConducteurResponseDTO registerConducteur(ConducteurRegisterRequestDTO dto);

    PassagerResponseDTO registerPassager(PassagerRegisterRequestDTO dto);

    LoginResponseDTO login(LoginRequestDTO dto);

    LoginResponseDTO refresh(RefreshTokenRequestDTO dto);

    void logout(RefreshTokenRequestDTO dto);
}
