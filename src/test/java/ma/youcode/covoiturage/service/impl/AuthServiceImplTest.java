package ma.youcode.covoiturage.service.impl;

import ma.youcode.covoiturage.dto.*;
import ma.youcode.covoiturage.entity.*;
import ma.youcode.covoiturage.exception.BusinessRuleException;
import ma.youcode.covoiturage.exception.UnauthorizedException;
import ma.youcode.covoiturage.mapper.ConducteurMapper;
import ma.youcode.covoiturage.mapper.PassagerMapper;
import ma.youcode.covoiturage.repository.ConducteurRepository;
import ma.youcode.covoiturage.repository.PassagerRepository;
import ma.youcode.covoiturage.repository.RefreshTokenRepository;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import ma.youcode.covoiturage.security.CustomUserDetailsService;
import ma.youcode.covoiturage.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private ConducteurRepository conducteurRepository;

    @Mock
    private PassagerRepository passagerRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private ConducteurMapper conducteurMapper;

    @Mock
    private PassagerMapper passagerMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    @DisplayName("Inscription conducteur : mot de passe haché en BCrypt et rôle CONDUCTEUR attribué")
    void registerConducteur_Succes_MotDePasseHache() {
        ConducteurRegisterRequestDTO dto = new ConducteurRegisterRequestDTO(
                "Alami", "Hamid", "hamid@test.ma", "Password123!", "0612345678", "PERM-001"
        );

        when(utilisateurRepository.existsByEmail("hamid@test.ma")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$hashedPassword");
        when(conducteurRepository.save(any(Conducteur.class))).thenAnswer(inv -> inv.getArgument(0));
        when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(inv -> inv.getArgument(0));
        when(conducteurMapper.toResponseDTO(any(Conducteur.class)))
                .thenReturn(new ConducteurResponseDTO(1L, "Alami", "Hamid", "hamid@test.ma", "0612345678", "PERM-001"));

        ConducteurResponseDTO result = authService.registerConducteur(dto);

        assertThat(result).isNotNull();
        assertThat(result.email()).isEqualTo("hamid@test.ma");

        ArgumentCaptor<Utilisateur> userCaptor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository).save(userCaptor.capture());
        Utilisateur savedUser = userCaptor.getValue();

        assertThat(savedUser.getPassword()).isEqualTo("$2a$10$hashedPassword");
        assertThat(savedUser.getRole()).isEqualTo(Role.CONDUCTEUR);
        assertThat(savedUser.getConducteur()).isNotNull();
        verify(passwordEncoder).encode("Password123!");
    }

    @Test
    @DisplayName("Inscription passager : mot de passe haché en BCrypt et rôle PASSAGER attribué")
    void registerPassager_Succes_MotDePasseHache() {
        PassagerRegisterRequestDTO dto = new PassagerRegisterRequestDTO(
                "Bennani", "Salma", "salma@test.ma", "Password123!", "0698765432"
        );

        when(utilisateurRepository.existsByEmail("salma@test.ma")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$hashedPassager");
        when(passagerRepository.save(any(Passager.class))).thenAnswer(inv -> inv.getArgument(0));
        when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(inv -> inv.getArgument(0));
        when(passagerMapper.toResponseDTO(any(Passager.class)))
                .thenReturn(new PassagerResponseDTO(1L, "Bennani", "Salma", "salma@test.ma", "0698765432"));

        PassagerResponseDTO result = authService.registerPassager(dto);

        assertThat(result).isNotNull();
        assertThat(result.email()).isEqualTo("salma@test.ma");

        ArgumentCaptor<Utilisateur> userCaptor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository).save(userCaptor.capture());
        Utilisateur savedUser = userCaptor.getValue();

        assertThat(savedUser.getPassword()).isEqualTo("$2a$10$hashedPassager");
        assertThat(savedUser.getRole()).isEqualTo(Role.PASSAGER);
        assertThat(savedUser.getPassager()).isNotNull();
        verify(passwordEncoder).encode("Password123!");
    }

    @Test
    @DisplayName("Inscription conducteur refusée si email déjà utilisé")
    void registerConducteur_EmailDejaUtilise_ThrowsBusinessRuleException() {
        ConducteurRegisterRequestDTO dto = new ConducteurRegisterRequestDTO(
                "Alami", "Hamid", "existant@test.ma", "Password123!", "0612345678", "PERM-001"
        );

        when(utilisateurRepository.existsByEmail("existant@test.ma")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerConducteur(dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Cet email est déjà utilisé");

        verify(conducteurRepository, never()).save(any());
        verify(utilisateurRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refresh refusé si le refresh token est révoqué")
    void refresh_TokenRevoque_ThrowsUnauthorizedException() {
        Utilisateur user = new Utilisateur();
        user.setEmail("hamid@test.ma");
        user.setRole(Role.CONDUCTEUR);

        RefreshToken revokedToken = new RefreshToken();
        revokedToken.setRevoked(true);
        revokedToken.setExpirationDate(Instant.now().plusSeconds(3600));
        revokedToken.setUtilisateur(user);

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequestDTO("raw-token")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Refresh token révoqué");
    }
}
