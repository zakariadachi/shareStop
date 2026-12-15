package ma.youcode.covoiturage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.covoiturage.dto.*;
import ma.youcode.covoiturage.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Inscription, connexion, renouvellement et déconnexion JWT")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register/conducteur")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscrire un conducteur")
    public ConducteurResponseDTO registerConducteur(
            @Valid @RequestBody ConducteurRegisterRequestDTO dto) {
        return authService.registerConducteur(dto);
    }

    @PostMapping("/register/passager")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscrire un passager")
    public PassagerResponseDTO registerPassager(
            @Valid @RequestBody PassagerRegisterRequestDTO dto) {
        return authService.registerPassager(dto);
    }

    @PostMapping("/login")
    @Operation(summary = "Authentifier un utilisateur et obtenir Access Token + Refresh Token")
    public LoginResponseDTO login(
            @Valid @RequestBody LoginRequestDTO dto) {
        return authService.login(dto);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renouveler l'Access Token avec rotation du Refresh Token")
    public LoginResponseDTO refresh(
            @Valid @RequestBody RefreshTokenRequestDTO dto) {
        return authService.refresh(dto);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Déconnecter l'utilisateur et révoquer son Refresh Token")
    public void logout(
            @Valid @RequestBody RefreshTokenRequestDTO dto) {
        authService.logout(dto);
    }
}
