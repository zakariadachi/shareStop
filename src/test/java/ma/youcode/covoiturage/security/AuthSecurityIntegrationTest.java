package ma.youcode.covoiturage.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import ma.youcode.covoiturage.dto.LoginResponseDTO;
import ma.youcode.covoiturage.entity.*;
import ma.youcode.covoiturage.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private ConducteurRepository conducteurRepository;

    @Autowired
    private PassagerRepository passagerRepository;

    @Autowired
    private VehiculeRepository vehiculeRepository;

    @Autowired
    private TrajetRepository trajetRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private LoginResponseDTO registerAndLoginConducteur(String email, String permis) throws Exception {
        String registerPayload = String.format("""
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
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist());

        return login(email, "Password123!");
    }

    private LoginResponseDTO registerAndLoginPassager(String email) throws Exception {
        String registerPayload = String.format("""
                {
                  "nom": "Bennani",
                  "prenom": "Salma",
                  "email": "%s",
                  "password": "Password123!",
                  "telephone": "0698765432"
                }
                """, email);

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist());

        return login(email, "Password123!");
    }

    private LoginResponseDTO login(String email, String password) throws Exception {
        String loginPayload = String.format("""
                {
                  "email": "%s",
                  "password": "%s"
                }
                """, email, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(), LoginResponseDTO.class);
    }

    @Test
    @DisplayName("Scénario 1 : Login avec identifiants valides -> 200, Access Token et Refresh Token")
    void scenario1_loginValide_RetourneAccessEtRefreshTokens() throws Exception {
        LoginResponseDTO tokens = registerAndLoginConducteur("s1.hamid@test.ma", "PERM-S1");

        assertThat(tokens.accessToken()).isNotBlank();
        assertThat(tokens.refreshToken()).isNotBlank();
        assertThat(tokens.tokenType()).isEqualTo("Bearer");

        Utilisateur user = utilisateurRepository.findByEmail("s1.hamid@test.ma").orElseThrow();
        assertThat(passwordEncoder.matches("Password123!", user.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Scénario 2 : Login avec mauvais mot de passe -> 401")
    void scenario2_loginMauvaisMotDePasse_401() throws Exception {
        registerAndLoginPassager("s2.salma@test.ma");

        String badLogin = """
                {
                  "email": "s2.salma@test.ma",
                  "password": "MauvaisPassword!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badLogin))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("Scénario 3 : Endpoint protégé avec token valide -> 200")
    void scenario3_endpointProtegeAvecTokenValide_200() throws Exception {
        LoginResponseDTO tokens = registerAndLoginPassager("s3.salma@test.ma");

        mockMvc.perform(get("/api/conducteurs")
                        .header("Authorization", "Bearer " + tokens.accessToken()))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Scénario 4 : Endpoint protégé sans token -> 401")
    void scenario4_endpointProtegeSansToken_401() throws Exception {
        mockMvc.perform(get("/api/conducteurs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.type").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("Scénario 5 : Endpoint protégé avec token expiré -> 401")
    void scenario5_endpointProtegeAvecTokenExpire_401() throws Exception {
        registerAndLoginPassager("s5.salma@test.ma");

        String expiredToken = Jwts.builder()
                .subject("s5.salma@test.ma")
                .claim("role", "ROLE_PASSAGER")
                .issuedAt(new Date(System.currentTimeMillis() - 600_000))
                .expiration(new Date(System.currentTimeMillis() - 10_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)))
                .compact();

        mockMvc.perform(get("/api/conducteurs")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("Scénario 6 : Renouvellement avec Refresh Token valide -> 200, rotation et ancien invalidé")
    void scenario6_refreshValide_RotationEtAncienInvalide() throws Exception {
        LoginResponseDTO initialTokens = registerAndLoginPassager("s6.salma@test.ma");

        String refreshPayload = String.format("""
                {
                  "refreshToken": "%s"
                }
                """, initialTokens.refreshToken());

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        LoginResponseDTO rotatedTokens = objectMapper.readValue(
                refreshResult.getResponse().getContentAsString(),
                LoginResponseDTO.class
        );
        assertThat(rotatedTokens.refreshToken()).isNotEqualTo(initialTokens.refreshToken());

        // L'ancien Refresh Token doit être invalidé (401)
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("Scénario 7 : Utilisation d'un Refresh Token révoqué après logout -> 401")
    void scenario7_refreshTokenRevoque_401() throws Exception {
        LoginResponseDTO tokens = registerAndLoginPassager("s7.salma@test.ma");

        String logoutPayload = String.format("""
                {
                  "refreshToken": "%s"
                }
                """, tokens.refreshToken());

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(logoutPayload))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(logoutPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("Scénario 8 : Un passager tente de publier un trajet -> 403")
    void scenario8_passagerPublieTrajet_403() throws Exception {
        LoginResponseDTO passagerTokens = registerAndLoginPassager("s8.passager@test.ma");

        String trajetPayload = """
                {
                  "placesProposees": 3,
                  "conducteurId": 1,
                  "vehiculeId": 1,
                  "pointsArret": [
                    { "ville": "Casablanca", "heurePassage": "2027-06-01T08:00:00", "prixDepuisDepart": 0.00, "ordre": 0 },
                    { "ville": "Marrakech", "heurePassage": "2027-06-01T11:00:00", "prixDepuisDepart": 80.00, "ordre": 1 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/trajets")
                        .header("Authorization", "Bearer " + passagerTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(trajetPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("Scénario 9 : Un conducteur tente de réserver une place -> 403")
    void scenario9_conducteurReservePlace_403() throws Exception {
        LoginResponseDTO conducteurTokens = registerAndLoginConducteur("s9.hamid@test.ma", "PERM-S9");

        String reservationPayload = """
                {
                  "passagerId": 1,
                  "trajetId": 1,
                  "pointDepartId": 1,
                  "pointArriveeId": 2,
                  "nombrePlaces": 1
                }
                """;

        mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + conducteurTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("Scénario 10 : Un passager consulte la réservation d'un autre passager -> 403")
    void scenario10_passagerConsulteReservationAutrePassager_403() throws Exception {
        LoginResponseDTO conducteurTokens = registerAndLoginConducteur("s10.cond@test.ma", "PERM-S10");
        LoginResponseDTO passager1Tokens = registerAndLoginPassager("s10.p1@test.ma");
        LoginResponseDTO passager2Tokens = registerAndLoginPassager("s10.p2@test.ma");

        Conducteur conducteur = utilisateurRepository.findByEmail("s10.cond@test.ma").orElseThrow().getConducteur();
        Passager passager1 = utilisateurRepository.findByEmail("s10.p1@test.ma").orElseThrow().getPassager();

        Vehicule vehicule = new Vehicule();
        vehicule.setMarque("Dacia");
        vehicule.setModele("Logan");
        vehicule.setImmatriculation("S10-123-A");
        vehicule.setCouleur("Gris");
        vehicule.setCapaciteMaximale(4);
        vehicule.setConducteur(conducteur);
        vehiculeRepository.save(vehicule);

        Trajet trajet = new Trajet();
        trajet.setConducteur(conducteur);
        trajet.setVehicule(vehicule);
        trajet.setPlacesProposees(3);
        trajet.setStatut(StatutTrajet.PUBLIE);

        PointArret p1 = new PointArret();
        p1.setVille("Rabat");
        p1.setOrdre(0);
        p1.setHeurePassage(LocalDateTime.now().plusDays(2));
        p1.setPrixDepuisDepart(BigDecimal.ZERO);
        p1.setTrajet(trajet);

        PointArret p2 = new PointArret();
        p2.setVille("Casablanca");
        p2.setOrdre(1);
        p2.setHeurePassage(LocalDateTime.now().plusDays(2).plusHours(1));
        p2.setPrixDepuisDepart(new BigDecimal("40.00"));
        p2.setTrajet(trajet);

        trajet.getPointsArret().add(p1);
        trajet.getPointsArret().add(p2);
        trajetRepository.save(trajet);

        Reservation reservation = new Reservation();
        reservation.setPassager(passager1);
        reservation.setTrajet(trajet);
        reservation.setPointDepart(p1);
        reservation.setPointArrivee(p2);
        reservation.setNombrePlaces(1);
        reservation.setMontantTotal(new BigDecimal("40.00"));
        reservation.setDateReservation(LocalDateTime.now());
        reservation.setStatut(StatutReservation.CONFIRMEE);
        reservationRepository.save(reservation);

        // Passager 1 peut consulter sa réservation (200)
        mockMvc.perform(get("/api/reservations/" + reservation.getId())
                        .header("Authorization", "Bearer " + passager1Tokens.accessToken()))
                .andExpect(status().isOk());

        // Passager 2 ne peut pas consulter la réservation de Passager 1 (403)
        mockMvc.perform(get("/api/reservations/" + reservation.getId())
                        .header("Authorization", "Bearer " + passager2Tokens.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("Scénario 11 : Un conducteur modifie le véhicule d'un autre conducteur -> 403")
    void scenario11_conducteurModifieVehiculeAutreConducteur_403() throws Exception {
        registerAndLoginConducteur("s11.c1@test.ma", "PERM-S11-1");
        LoginResponseDTO conducteur2Tokens = registerAndLoginConducteur("s11.c2@test.ma", "PERM-S11-2");

        Conducteur conducteur1 = utilisateurRepository.findByEmail("s11.c1@test.ma").orElseThrow().getConducteur();

        Vehicule vehicule1 = new Vehicule();
        vehicule1.setMarque("Renault");
        vehicule1.setModele("Clio");
        vehicule1.setImmatriculation("S11-999-B");
        vehicule1.setCouleur("Noir");
        vehicule1.setCapaciteMaximale(4);
        vehicule1.setConducteur(conducteur1);
        vehiculeRepository.save(vehicule1);

        String updatePayload = String.format("""
                {
                  "marque": "Renault",
                  "modele": "Megane",
                  "immatriculation": "S11-999-B",
                  "couleur": "Blanc",
                  "capaciteMaximale": 4,
                  "conducteurId": %d
                }
                """, conducteur1.getId());

        mockMvc.perform(put("/api/vehicules/" + vehicule1.getId())
                        .header("Authorization", "Bearer " + conducteur2Tokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("Accès public Swagger / OpenAPI sans token -> 200")
    void accesPublic_Swagger_200() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Accès public GET /api/trajets sans token -> 200 avec liste vide")
    void accesPublic_GetTrajets_ListeVide_200() throws Exception {
        mockMvc.perform(get("/api/trajets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("Accès public GET /api/trajets sans token -> 200 avec détails complets et places restantes, et /api/trajets/{id} reste protégé (401)")
    void accesPublic_GetTrajets_AvecDonnees_EtProtectionAutresEndpoints() throws Exception {
        registerAndLoginConducteur("public.cond@test.ma", "PERM-PUB-1");
        registerAndLoginPassager("public.pass@test.ma");

        Conducteur conducteur = utilisateurRepository.findByEmail("public.cond@test.ma").orElseThrow().getConducteur();
        Passager passager = utilisateurRepository.findByEmail("public.pass@test.ma").orElseThrow().getPassager();

        Vehicule vehicule = new Vehicule();
        vehicule.setMarque("Dacia");
        vehicule.setModele("Sandero");
        vehicule.setImmatriculation("PUB-100-A");
        vehicule.setCouleur("Blanc");
        vehicule.setCapaciteMaximale(4);
        vehicule.setConducteur(conducteur);
        vehiculeRepository.save(vehicule);

        Trajet trajet = new Trajet();
        trajet.setConducteur(conducteur);
        trajet.setVehicule(vehicule);
        trajet.setPlacesProposees(4);
        trajet.setStatut(StatutTrajet.PUBLIE);

        PointArret p1 = new PointArret();
        p1.setVille("Casablanca");
        p1.setOrdre(0);
        p1.setHeurePassage(LocalDateTime.now().plusDays(3));
        p1.setPrixDepuisDepart(BigDecimal.ZERO);
        p1.setTrajet(trajet);

        PointArret p2 = new PointArret();
        p2.setVille("Marrakech");
        p2.setOrdre(1);
        p2.setHeurePassage(LocalDateTime.now().plusDays(3).plusHours(3));
        p2.setPrixDepuisDepart(new BigDecimal("90.00"));
        p2.setTrajet(trajet);

        trajet.getPointsArret().add(p1);
        trajet.getPointsArret().add(p2);
        trajetRepository.save(trajet);

        Reservation reservation = new Reservation();
        reservation.setPassager(passager);
        reservation.setTrajet(trajet);
        reservation.setPointDepart(p1);
        reservation.setPointArrivee(p2);
        reservation.setNombrePlaces(1);
        reservation.setMontantTotal(new BigDecimal("90.00"));
        reservation.setDateReservation(LocalDateTime.now());
        reservation.setStatut(StatutReservation.CONFIRMEE);
        reservationRepository.save(reservation);

        mockMvc.perform(get("/api/trajets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(trajet.getId()))
                .andExpect(jsonPath("$[0].villeDepart").value("Casablanca"))
                .andExpect(jsonPath("$[0].villeArrivee").value("Marrakech"))
                .andExpect(jsonPath("$[0].placesProposees").value(4))
                .andExpect(jsonPath("$[0].placesRestantes").value(3))
                .andExpect(jsonPath("$[0].conducteurId").value(conducteur.getId()))
                .andExpect(jsonPath("$[0].vehiculeId").value(vehicule.getId()))
                .andExpect(jsonPath("$[0].pointsArret.length()").value(2));

        // Les autres endpoints de /api/trajets restent protégés sans token
        mockMvc.perform(get("/api/trajets/" + trajet.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/trajets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
