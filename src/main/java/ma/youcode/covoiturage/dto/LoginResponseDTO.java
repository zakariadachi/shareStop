package ma.youcode.covoiturage.dto;

public record LoginResponseDTO(
        String accessToken,
        String refreshToken,
        String tokenType
) {}
