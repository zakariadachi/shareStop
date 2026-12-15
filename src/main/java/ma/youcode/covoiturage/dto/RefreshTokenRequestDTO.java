package ma.youcode.covoiturage.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequestDTO(
        @NotBlank(message = "Le refresh token est obligatoire")
        String refreshToken
) {}
