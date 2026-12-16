package ma.youcode.covoiturage.paiement.controller;

import ma.youcode.covoiturage.exception.BusinessRuleException;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.paiement.dto.request.PaiementRequest;
import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import ma.youcode.covoiturage.paiement.enums.ModePaiement;
import ma.youcode.covoiturage.paiement.enums.StatutPaiement;
import ma.youcode.covoiturage.paiement.service.PaiementService;
import ma.youcode.covoiturage.security.CustomUserDetailsService;
import ma.youcode.covoiturage.security.JwtService;
import ma.youcode.covoiturage.security.SecurityConfig;
import ma.youcode.covoiturage.security.SecurityErrorHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaiementController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class PaiementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PaiementService paiementService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @DisplayName("POST /api/paiements -> 201 Created avec format JSON attendu")
    @WithMockUser(username = "salma@test.ma", roles = "PASSAGER")
    void payer_Valide_201() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 10, 0);
        PaiementRequest request = new PaiementRequest(1L, ModePaiement.CARTE);
        PaiementResponse response = new PaiementResponse(
                10L, 1L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE, now, null
        );

        when(paiementService.payer(any(PaiementRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.reservationId").value(1))
                .andExpect(jsonPath("$.montant").value(50.00))
                .andExpect(jsonPath("$.mode").value("CARTE"))
                .andExpect(jsonPath("$.statut").value("PAYE"))
                .andExpect(jsonPath("$.datePaiement").isNotEmpty())
                .andExpect(jsonPath("$.dateRemboursement").isEmpty());
    }

    @Test
    @DisplayName("POST /api/paiements sans reservationId -> 400 Bad Request et ErrorResponse JSON")
    @WithMockUser(username = "salma@test.ma", roles = "PASSAGER")
    void payer_SansReservationId_400() throws Exception {
        String payload = """
                {
                  "mode": "CARTE"
                }
                """;

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.type").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/paiements"));
    }

    @Test
    @DisplayName("POST /api/paiements sans token -> 401 Unauthorized")
    void payer_SansAuthentification_401() throws Exception {
        PaiementRequest request = new PaiementRequest(1L, ModePaiement.ESPECES);

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.type").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /api/paiements par un CONDUCTEUR -> 403 Forbidden via @PreAuthorize")
    @WithMockUser(username = "hamid@test.ma", roles = "CONDUCTEUR")
    void payer_RoleConducteur_403() throws Exception {
        PaiementRequest request = new PaiementRequest(1L, ModePaiement.CARTE);

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.type").value("FORBIDDEN"))
                .andExpect(jsonPath("$.path").value("/api/paiements"));
    }

    @Test
    @DisplayName("POST /api/paiements pour réservation d'un autre passager -> 403 Forbidden")
    @WithMockUser(username = "imane@test.ma", roles = "PASSAGER")
    void payer_AutrePassager_403() throws Exception {
        PaiementRequest request = new PaiementRequest(1L, ModePaiement.CARTE);
        when(paiementService.payer(any(PaiementRequest.class)))
                .thenThrow(new ForbiddenException("Vous ne pouvez payer que vos propres réservations"));

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.type").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("Vous ne pouvez payer que vos propres réservations"))
                .andExpect(jsonPath("$.path").value("/api/paiements"));
    }

    @Test
    @DisplayName("POST /api/paiements pour réservation inexistante -> 404 Not Found")
    @WithMockUser(username = "salma@test.ma", roles = "PASSAGER")
    void payer_ReservationInexistante_404() throws Exception {
        PaiementRequest request = new PaiementRequest(999L, ModePaiement.CARTE);
        when(paiementService.payer(any(PaiementRequest.class)))
                .thenThrow(new ResourceNotFoundException("Reservation introuvable"));

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.type").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Reservation introuvable"))
                .andExpect(jsonPath("$.path").value("/api/paiements"));
    }

    @Test
    @DisplayName("POST /api/paiements pour réservation déjà payée ou annulée -> 409 Conflict")
    @WithMockUser(username = "salma@test.ma", roles = "PASSAGER")
    void payer_RegleMetierEnfreinte_409() throws Exception {
        PaiementRequest request = new PaiementRequest(1L, ModePaiement.CARTE);
        when(paiementService.payer(any(PaiementRequest.class)))
                .thenThrow(new BusinessRuleException("Cette réservation a déjà été payée"));

        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.type").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Cette réservation a déjà été payée"))
                .andExpect(jsonPath("$.path").value("/api/paiements"));
    }

    @Test
    @DisplayName("GET /api/paiements/{id} -> 200 OK")
    @WithMockUser(username = "salma@test.ma", roles = "PASSAGER")
    void trouverParId_200() throws Exception {
        PaiementResponse response = new PaiementResponse(
                10L, 1L, new BigDecimal("50.00"), ModePaiement.ESPECES, StatutPaiement.PAYE,
                LocalDateTime.of(2026, 12, 16, 10, 0), null
        );
        when(paiementService.trouverParId(10L)).thenReturn(response);

        mockMvc.perform(get("/api/paiements/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.mode").value("ESPECES"))
                .andExpect(jsonPath("$.statut").value("PAYE"));
    }

    @Test
    @DisplayName("GET /api/paiements/mes-paiements -> 200 OK avec pagination")
    @WithMockUser(username = "salma@test.ma", roles = "PASSAGER")
    void trouverMesPaiements_200() throws Exception {
        PaiementResponse response = new PaiementResponse(
                10L, 1L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE,
                LocalDateTime.of(2026, 12, 16, 10, 0), null
        );
        when(paiementService.trouverMesPaiements(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/paiements/mes-paiements?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].montant").value(50.00))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("POST /api/paiements/{id}/remboursement -> 200 OK avec statut REMBOURSE")
    @WithMockUser(username = "karim@test.ma", roles = "PASSAGER")
    void rembourser_200() throws Exception {
        LocalDateTime paidAt = LocalDateTime.of(2026, 12, 16, 10, 0);
        LocalDateTime refundedAt = LocalDateTime.of(2026, 12, 16, 11, 0);
        PaiementResponse response = new PaiementResponse(
                20L, 2L, new BigDecimal("160.00"), ModePaiement.CARTE, StatutPaiement.REMBOURSE, paidAt, refundedAt
        );
        when(paiementService.rembourser(20L)).thenReturn(response);

        mockMvc.perform(post("/api/paiements/20/remboursement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.montant").value(160.00))
                .andExpect(jsonPath("$.statut").value("REMBOURSE"))
                .andExpect(jsonPath("$.dateRemboursement").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/paiements/{id}/remboursement quand réservation confirmée -> 409 Conflict")
    @WithMockUser(username = "karim@test.ma", roles = "PASSAGER")
    void rembourser_ReservationNonAnnulee_409() throws Exception {
        when(paiementService.rembourser(20L))
                .thenThrow(new BusinessRuleException("Le remboursement est possible uniquement si la réservation est annulée"));

        mockMvc.perform(post("/api/paiements/20/remboursement"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.type").value("CONFLICT"))
                .andExpect(jsonPath("$.path").value("/api/paiements/20/remboursement"));
    }
}
