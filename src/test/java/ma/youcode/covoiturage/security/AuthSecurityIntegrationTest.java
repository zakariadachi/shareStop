package ma.youcode.covoiturage.security;

import ma.youcode.covoiturage.entity.Role;
import ma.youcode.covoiturage.entity.Utilisateur;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("Inscription réussie d'un conducteur : 201, hash BCrypt, rôle CONDUCTEUR, sans mot de passe exposé")
    void registerConducteur_Succes_EtHashBCrypt() throws Exception {
        String payload = """
                {
                  "nom": "Alami",
                  "prenom": "Hamid",
                  "email": "hamid.conducteur@test.ma",
                  "password": "Password123!",
                  "telephone": "0612345678",
                  "numeroPermis": "PERM-1001"
                }
                """;

        mockMvc.perform(post("/api/auth/register/conducteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("hamid.conducteur@test.ma"))
                .andExpect(jsonPath("$.password").doesNotExist());

        Utilisateur saved = utilisateurRepository.findByEmail("hamid.conducteur@test.ma").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.CONDUCTEUR);
        assertThat(saved.getConducteur()).isNotNull();
        assertThat(saved.getPassager()).isNull();
        assertThat(saved.getPassword()).isNotEqualTo("Password123!");
        assertThat(saved.getPassword()).startsWith("$2");
        assertThat(passwordEncoder.matches("Password123!", saved.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Inscription réussie d'un passager : 201, hash BCrypt, rôle PASSAGER, sans mot de passe exposé")
    void registerPassager_Succes_EtHashBCrypt() throws Exception {
        String payload = """
                {
                  "nom": "Bennani",
                  "prenom": "Salma",
                  "email": "salma.passager@test.ma",
                  "password": "Password123!",
                  "telephone": "0698765432"
                }
                """;

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("salma.passager@test.ma"))
                .andExpect(jsonPath("$.password").doesNotExist());

        Utilisateur saved = utilisateurRepository.findByEmail("salma.passager@test.ma").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.PASSAGER);
        assertThat(saved.getPassager()).isNotNull();
        assertThat(saved.getConducteur()).isNull();
        assertThat(saved.getPassword()).isNotEqualTo("Password123!");
        assertThat(passwordEncoder.matches("Password123!", saved.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Refus d'un email déjà utilisé : 409 Conflict")
    void register_EmailDejaUtilise_Conflict() throws Exception {
        String conducteurPayload = """
                {
                  "nom": "Alami",
                  "prenom": "Hamid",
                  "email": "doublon@test.ma",
                  "password": "Password123!",
                  "telephone": "0612345678",
                  "numeroPermis": "PERM-2001"
                }
                """;

        mockMvc.perform(post("/api/auth/register/conducteur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conducteurPayload))
                .andExpect(status().isCreated());

        String passagerPayload = """
                {
                  "nom": "Karimi",
                  "prenom": "Karim",
                  "email": "doublon@test.ma",
                  "password": "Password123!",
                  "telephone": "0611111111"
                }
                """;

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passagerPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("Cet email est déjà utilisé"));
    }

    @Test
    @DisplayName("Refus d'un mot de passe inférieur à 8 caractères : 400 Bad Request")
    void register_MotDePasseTropCourt_BadRequest() throws Exception {
        String payload = """
                {
                  "nom": "Bennani",
                  "prenom": "Salma",
                  "email": "court@test.ma",
                  "password": "1234567",
                  "telephone": "0698765432"
                }
                """;

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("Accès à un endpoint protégé sans authentification : 401 Unauthorized")
    void accesProtege_SansAuth_Unauthorized() throws Exception {
        mockMvc.perform(get("/api/conducteurs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Authentification HTTP Basic avec email et mot de passe corrects : 200 OK")
    void accesProtege_AvecAuthCorrecte_Ok() throws Exception {
        String payload = """
                {
                  "nom": "Tazi",
                  "prenom": "Omar",
                  "email": "omar.auth@test.ma",
                  "password": "SecretPassword1!",
                  "telephone": "0655443322"
                }
                """;

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/passagers")
                        .with(httpBasic("omar.auth@test.ma", "SecretPassword1!")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Refus d'un mot de passe incorrect : 401 Unauthorized")
    void accesProtege_MotDePasseIncorrect_Unauthorized() throws Exception {
        String payload = """
                {
                  "nom": "Tazi",
                  "prenom": "Omar",
                  "email": "omar.wrongpass@test.ma",
                  "password": "SecretPassword1!",
                  "telephone": "0655443322"
                }
                """;

        mockMvc.perform(post("/api/auth/register/passager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/passagers")
                        .with(httpBasic("omar.wrongpass@test.ma", "MauvaisMotDePasse")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Refus d'un email inexistant : 401 Unauthorized")
    void accesProtege_EmailInexistant_Unauthorized() throws Exception {
        mockMvc.perform(get("/api/passagers")
                        .with(httpBasic("inexistant@test.ma", "Password123!")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Accès aux endpoints publics (Swagger / OpenAPI) sans authentification")
    void accesPublic_Swagger_SansAuth_Ok() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }
}
