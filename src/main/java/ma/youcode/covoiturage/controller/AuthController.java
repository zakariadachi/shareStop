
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
@Tag(name = "Authentification", description = "Inscription des utilisateurs")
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
    @Operation(summary = "Authentifier un utilisateur")
    public LoginResponseDTO login(
            @Valid @RequestBody LoginRequestDTO dto) {

        return authService.login(dto);
    }
}
