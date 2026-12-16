package ma.youcode.covoiturage.paiement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.covoiturage.exception.ErrorResponse;
import ma.youcode.covoiturage.paiement.dto.request.PaiementRequest;
import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import ma.youcode.covoiturage.paiement.service.PaiementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/paiements")
@RequiredArgsConstructor
@Tag(name = "Paiements", description = "Gestion des paiements simulés et des remboursements")
public class PaiementController {

    private final PaiementService paiementService;

    @Operation(summary = "Payer une réservation", description = "Enregistre le paiement simulé d'une réservation confirmée appartenant au passager connecté.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Paiement effectué avec succès",
                    content = @Content(schema = @Schema(implementation = PaiementResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides (reservationId ou mode manquant)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Accès refusé — réservé au passager propriétaire de la réservation",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Règle métier enfreinte (réservation non confirmée ou déjà payée)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasRole('PASSAGER')")
    public ResponseEntity<PaiementResponse> payer(@Valid @RequestBody PaiementRequest request) {
        PaiementResponse response = paiementService.payer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Consulter un paiement", description = "Retourne les détails d'un paiement appartenant au passager connecté.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paiement trouvé",
                    content = @Content(schema = @Schema(implementation = PaiementResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Accès refusé — le paiement ne vous appartient pas",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Paiement introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('PASSAGER')")
    public ResponseEntity<PaiementResponse> trouverParId(
            @Parameter(description = "Identifiant du paiement", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(paiementService.trouverParId(id));
    }

    @Operation(summary = "Lister mes paiements", description = "Retourne la liste paginée des paiements du passager connecté.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des paiements retournée avec succès"),
            @ApiResponse(responseCode = "401", description = "Authentification requise",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Accès refusé — rôle PASSAGER requis",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/mes-paiements")
    @PreAuthorize("hasRole('PASSAGER')")
    public ResponseEntity<Page<PaiementResponse>> trouverMesPaiements(
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(paiementService.trouverMesPaiements(pageable));
    }

    @Operation(summary = "Rembourser un paiement", description = "Rembourse un paiement PAYE lorsque la réservation associée a été annulée.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paiement remboursé avec succès",
                    content = @Content(schema = @Schema(implementation = PaiementResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentification requise",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Accès refusé — le paiement ne vous appartient pas",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Paiement introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Règle métier enfreinte (réservation non annulée ou paiement déjà remboursé)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/remboursement")
    @PreAuthorize("hasRole('PASSAGER')")
    public ResponseEntity<PaiementResponse> rembourser(
            @Parameter(description = "Identifiant du paiement à rembourser", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(paiementService.rembourser(id));
    }
}
