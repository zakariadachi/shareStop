package ma.youcode.covoiturage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import ma.youcode.covoiturage.service.AuthService;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final ConducteurRepository conducteurRepository;
    private final PassagerRepository passagerRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ConducteurMapper conducteurMapper;
    private final PassagerMapper passagerMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpiration;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    @Transactional
    public ConducteurResponseDTO registerConducteur(ConducteurRegisterRequestDTO dto) {
        if (utilisateurRepository.existsByEmail(dto.email())) {
            throw new BusinessRuleException("Cet email est déjà utilisé");
        }

        Conducteur conducteur = new Conducteur();
        conducteur.setNom(dto.nom());
        conducteur.setPrenom(dto.prenom());
        conducteur.setTelephone(dto.telephone());
        conducteur.setNumeroPermis(dto.numeroPermis());
        conducteurRepository.save(conducteur);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setEmail(dto.email());
        utilisateur.setPassword(passwordEncoder.encode(dto.password()));
        utilisateur.setRole(Role.CONDUCTEUR);
        utilisateur.setConducteur(conducteur);
        utilisateurRepository.save(utilisateur);

        conducteur.setUtilisateur(utilisateur);
        log.info("Inscription du conducteur avec l'email : {}", dto.email());
        return conducteurMapper.toResponseDTO(conducteur);
    }

    @Override
    @Transactional
    public PassagerResponseDTO registerPassager(PassagerRegisterRequestDTO dto) {
        if (utilisateurRepository.existsByEmail(dto.email())) {
            throw new BusinessRuleException("Cet email est déjà utilisé");
        }

        Passager passager = new Passager();
        passager.setNom(dto.nom());
        passager.setPrenom(dto.prenom());
        passager.setTelephone(dto.telephone());
        passagerRepository.save(passager);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setEmail(dto.email());
        utilisateur.setPassword(passwordEncoder.encode(dto.password()));
        utilisateur.setRole(Role.PASSAGER);
        utilisateur.setPassager(passager);
        utilisateurRepository.save(utilisateur);

        passager.setUtilisateur(utilisateur);
        log.info("Inscription du passager avec l'email : {}", dto.email());
        return passagerMapper.toResponseDTO(passager);
    }

    @Override
    @Transactional
    public LoginResponseDTO login(LoginRequestDTO dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email(), dto.password())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        Utilisateur utilisateur = utilisateurRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Utilisateur introuvable"));

        String accessToken = jwtService.generateToken(userDetails);
        String rawRefreshToken = createAndSaveRefreshToken(utilisateur);

        MDC.put("user", utilisateur.getEmail());
        MDC.put("role", utilisateur.getRole().name());
        log.info("Connexion réussie pour l'utilisateur {} ({})", utilisateur.getEmail(), utilisateur.getRole());

        return new LoginResponseDTO(accessToken, rawRefreshToken, "Bearer");
    }

    @Override
    @Transactional
    public LoginResponseDTO refresh(RefreshTokenRequestDTO dto) {
        String tokenHash = hashToken(dto.refreshToken());
        RefreshToken existingToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> {
                    log.warn("Tentative de rafraîchissement avec un refresh token invalide");
                    return new UnauthorizedException("Refresh token invalide");
                });

        if (existingToken.isRevoked()) {
            log.warn("Tentative de réutilisation d'un refresh token révoqué pour l'utilisateur {}", existingToken.getUtilisateur().getEmail());
            throw new UnauthorizedException("Refresh token révoqué");
        }

        if (existingToken.getExpirationDate().isBefore(Instant.now())) {
            existingToken.setRevoked(true);
            refreshTokenRepository.save(existingToken);
            log.warn("Tentative d'utilisation d'un refresh token expiré pour l'utilisateur {}", existingToken.getUtilisateur().getEmail());
            throw new UnauthorizedException("Refresh token expiré");
        }

        // Rotation obligatoire : révocation de l'ancien token
        existingToken.setRevoked(true);
        refreshTokenRepository.save(existingToken);

        Utilisateur utilisateur = existingToken.getUtilisateur();
        UserDetails userDetails = userDetailsService.loadUserByUsername(utilisateur.getEmail());
        String newAccessToken = jwtService.generateToken(userDetails);
        String newRawRefreshToken = createAndSaveRefreshToken(utilisateur);

        MDC.put("user", utilisateur.getEmail());
        MDC.put("role", utilisateur.getRole().name());
        log.info("Renouvellement de token réussi pour l'utilisateur {}", utilisateur.getEmail());

        return new LoginResponseDTO(newAccessToken, newRawRefreshToken, "Bearer");
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequestDTO dto) {
        String tokenHash = hashToken(dto.refreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            MDC.put("user", token.getUtilisateur().getEmail());
            MDC.put("role", token.getUtilisateur().getRole().name());
            log.info("Déconnexion et révocation du refresh token pour l'utilisateur {}", token.getUtilisateur().getEmail());
        });
    }

    private String createAndSaveRefreshToken(Utilisateur utilisateur) {
        byte[] randomBytes = new byte[48];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setExpirationDate(Instant.now().plusMillis(refreshExpiration));
        refreshToken.setRevoked(false);
        refreshToken.setUtilisateur(utilisateur);
        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algorithme SHA-256 indisponible", e);
        }
    }
}
