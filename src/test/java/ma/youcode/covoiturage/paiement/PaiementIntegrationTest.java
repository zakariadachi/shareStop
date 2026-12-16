package ma.youcode.covoiturage.paiement;

import ma.youcode.covoiturage.dto.LoginResponseDTO;
import ma.youcode.covoiturage.dto.ReservationResponseDTO;
import ma.youcode.covoiturage.dto.TrajetResponseDTO;
import ma.youcode.covoiturage.dto.VehiculeResponseDTO;
import ma.youcode.covoiturage.entity.Conducteur;
import ma.youcode.covoiturage.entity.Passager;
import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class PaiementIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private LoginResponseDTO registerAndLoginConducteur(String email, String permis) throws Exception {
        String payload = String.format("""
                {
                  "nom": "Alami",
                  "prenom": "Hamid",
                  "email": "%s",
                  "password": "Password123!",
                  "telephone": "0612345678",
                  "numeroPermis": "%s"
                }
                """, email, permis);

        mockMvc.perform(post("/api/auth/register/conducteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        return login(email, "Password123!");
    }

    private LoginResponseDTO registerAndLoginPassager(String nom, String prenom, String email) throws Exception {
        String payload = String.format("""
                {
                  "nom": "%s",
                  "prenom": "%s",
                  "email": "%s",
                  "password": "Password123!",
                  "telephone": "0698765432"
                }
                """, nom, prenom, email);

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        return login(email, "Password123!");
    }

    private LoginResponseDTO login(String email, String password) throws Exception {
        String payload = String.format("""
                {
                  "email": "%s",
                  "password": "%s"
                }
                """, email, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(), LoginResponseDTO.class);
    }

    private TrajetResponseDTO creerTrajet(
            String conducteurToken,
            Long conducteurId,
            String immatriculation,
            String villeDepart,
            String villeArrivee,
            String prix
    ) throws Exception {
        String vehiculePayload = String.format("""
                {
                  "marque": "Dacia",
                  "modele": "Duster",
                  "immatriculation": "%s",
                  "couleur": "Gris",
                  "capaciteMaximale": 4,
                  "conducteurId": %d
                }
                """, immatriculation, conducteurId);

        MvcResult vehiculeResult = mockMvc.perform(post("/api/vehicules")
                        .header("Authorization", "Bearer " + conducteurToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehiculePayload))
                .andExpect(status().isCreated())
                .andReturn();

        VehiculeResponseDTO vehicule = objectMapper.readValue(
                vehiculeResult.getResponse().getContentAsString(),
                VehiculeResponseDTO.class
        );

        String departTime = LocalDateTime.now().plusDays(3).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        String arriveeTime = LocalDateTime.now().plusDays(3).plusHours(2).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        String trajetPayload = String.format("""
                {
                  "placesProposees": 3,
                  "conducteurId": %d,
                  "vehiculeId": %d,
                  "pointsArret": [
                    { "ville": "%s", "heurePassage": "%s", "prixDepuisDepart": 0.00, "ordre": 0 },
                    { "ville": "%s", "heurePassage": "%s", "prixDepuisDepart": %s, "ordre": 1 }
                  ]
                }
                """, conducteurId, vehicule.id(), villeDepart, departTime, villeArrivee, arriveeTime, prix);

        MvcResult trajetResult = mockMvc.perform(post("/api/trajets")
                        .header("Authorization", "Bearer " + conducteurToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(trajetPayload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readValue(trajetResult.getResponse().getContentAsString(), TrajetResponseDTO.class);
    }

    private ReservationResponseDTO creerReservation(
            String passagerToken,
            Long passagerId,
            TrajetResponseDTO trajet,
            int nombrePlaces
    ) throws Exception {
        Long pointDepartId = trajet.pointsArret().get(0).id();
        Long pointArriveeId = trajet.pointsArret().get(1).id();

        String payload = String.format("""
                {
                  "passagerId": %d,
                  "trajetId": %d,
                  "pointDepartId": %d,
                  "pointArriveeId": %d,
                  "nombrePlaces": %d
                }
                """, passagerId, trajet.id(), pointDepartId, pointArriveeId, nombrePlaces);

        MvcResult result = mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + passagerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(), ReservationResponseDTO.class);
    }

    @Test
    @DisplayName("Scénario complet : réserver, payer (160.00 DH), consulter, lister, annuler, rembourser (Scénario 9)")
    void scenarioComplet_ReserverPayerAnnulerRembourser() throws Exception {
        LoginResponseDTO hamidTokens = registerAndLoginConducteur("int.hamid@test.ma", "PERM-INT-1");
        LoginResponseDTO karimTokens = registerAndLoginPassager("Tazi", "Karim", "int.karim@test.ma");

        Conducteur hamid = utilisateurRepository.findByEmail("int.hamid@test.ma").orElseThrow().getConducteur();
        Passager karim = utilisateurRepository.findByEmail("int.karim@test.ma").orElseThrow().getPassager();

        TrajetResponseDTO trajet = creerTrajet(
                hamidTokens.accessToken(), hamid.getId(), "INT-100-A", "Casablanca", "Marrakech", "80.00"
        );

        ReservationResponseDTO reservation = creerReservation(karimTokens.accessToken(), karim.getId(), trajet, 2);
        assertThat(reservation.montantTotal()).isEqualByComparingTo("160.00");

        // 1. Payer la réservation -> 201, 160.00 DH, statut PAYE
        String paiementPayload = String.format("""
                {
                  "reservationId": %d,
                  "mode": "CARTE"
                }
                """, reservation.id());

        MvcResult paiementResult = mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + karimTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paiementPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reservationId").value(reservation.id()))
                .andExpect(jsonPath("$.montant").value(160.00))
                .andExpect(jsonPath("$.mode").value("CARTE"))
                .andExpect(jsonPath("$.statut").value("PAYE"))
                .andExpect(jsonPath("$.datePaiement").isNotEmpty())
                .andReturn();

        PaiementResponse paiement = objectMapper.readValue(
                paiementResult.getResponse().getContentAsString(),
                PaiementResponse.class
        );

        // 2. Consulter le paiement -> 200
        mockMvc.perform(get("/api/paiements/" + paiement.id())
                        .header("Authorization", "Bearer " + karimTokens.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paiement.id()))
                .andExpect(jsonPath("$.statut").value("PAYE"));

        // 3. Lister ses paiements -> 200 paginé
        mockMvc.perform(get("/api/paiements/mes-paiements?page=0&size=10")
                        .header("Authorization", "Bearer " + karimTokens.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(paiement.id()))
                .andExpect(jsonPath("$.totalElements").value(1));

        // 4. Remboursement refusé tant que la réservation est CONFIRMEE -> 409 (Scénario 10)
        mockMvc.perform(post("/api/paiements/" + paiement.id() + "/remboursement")
                        .header("Authorization", "Bearer " + karimTokens.accessToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        // 5. Annuler la réservation -> 204
        mockMvc.perform(post("/api/reservations/" + reservation.id() + "/annuler/" + karim.getId())
                        .header("Authorization", "Bearer " + karimTokens.accessToken()))
                .andExpect(status().isNoContent());

        // 6. Rembourser le paiement -> 200, statut REMBOURSE
        mockMvc.perform(post("/api/paiements/" + paiement.id() + "/remboursement")
                        .header("Authorization", "Bearer " + karimTokens.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paiement.id()))
                .andExpect(jsonPath("$.statut").value("REMBOURSE"))
                .andExpect(jsonPath("$.dateRemboursement").isNotEmpty());
    }

    @Test
    @DisplayName("Scénarios de validation 1 à 8 : paiement nominal, doublon, accès interdit, annulée, introuvable, conducteur, validation, sans token")
    void scenariosValidationPaiement() throws Exception {
        LoginResponseDTO hamidTokens = registerAndLoginConducteur("val.hamid@test.ma", "PERM-VAL-1");
        LoginResponseDTO salmaTokens = registerAndLoginPassager("Bennani", "Salma", "val.salma@test.ma");
        LoginResponseDTO imaneTokens = registerAndLoginPassager("Idrissi", "Imane", "val.imane@test.ma");
        LoginResponseDTO karimTokens = registerAndLoginPassager("Tazi", "Karim", "val.karim@test.ma");

        Conducteur hamid = utilisateurRepository.findByEmail("val.hamid@test.ma").orElseThrow().getConducteur();
        Passager salma = utilisateurRepository.findByEmail("val.salma@test.ma").orElseThrow().getPassager();
        Passager karim = utilisateurRepository.findByEmail("val.karim@test.ma").orElseThrow().getPassager();

        TrajetResponseDTO trajet = creerTrajet(
                hamidTokens.accessToken(), hamid.getId(), "VAL-200-B", "Settat", "Marrakech", "50.00"
        );

        ReservationResponseDTO resSalma = creerReservation(salmaTokens.accessToken(), salma.getId(), trajet, 1);
        ReservationResponseDTO resKarim = creerReservation(karimTokens.accessToken(), karim.getId(), trajet, 1);

        // Scénario 1 : Salma paie sa réservation CONFIRMEE (Settat -> Marrakech) -> 201 ; 50.00 DH ; PAYE
        String salmaPaiementPayload = String.format("""
                {
                  "reservationId": %d,
                  "mode": "CARTE"
                }
                """, resSalma.id());

        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + salmaTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salmaPaiementPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.montant").value(50.00))
                .andExpect(jsonPath("$.statut").value("PAYE"));

        // Scénario 2 : Salma paie une deuxième fois la même réservation -> 409
        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + salmaTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salmaPaiementPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        // Scénario 3 : Imane tente de payer la réservation de Salma -> 403
        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + imaneTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salmaPaiementPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // Scénario 4 : Karim annule sa réservation puis tente de la payer -> 409
        mockMvc.perform(post("/api/reservations/" + resKarim.id() + "/annuler/" + karim.getId())
                        .header("Authorization", "Bearer " + karimTokens.accessToken()))
                .andExpect(status().isNoContent());

        String karimPaiementPayload = String.format("""
                {
                  "reservationId": %d,
                  "mode": "ESPECES"
                }
                """, resKarim.id());

        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + karimTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(karimPaiementPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        // Scénario 5 : Paiement d'une réservation inexistante -> 404
        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + salmaTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reservationId": 99999,
                                  "mode": "CARTE"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));

        // Scénario 6 : Hamid (conducteur) tente de payer -> 403
        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + hamidTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salmaPaiementPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // Scénario 7 : Requête de paiement sans reservationId -> 400
        mockMvc.perform(post("/api/paiements")
                        .header("Authorization", "Bearer " + salmaTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mode": "CARTE"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Scénario 8 : Requête sans token -> 401
        mockMvc.perform(post("/api/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salmaPaiementPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }
}
