package ma.youcode.covoiturage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.covoiturage.dto.*;
import ma.youcode.covoiturage.entity.*;
import ma.youcode.covoiturage.exception.BusinessRuleException;
import ma.youcode.covoiturage.mapper.ConducteurMapper;
import ma.youcode.covoiturage.mapper.PassagerMapper;
import ma.youcode.covoiturage.repository.ConducteurRepository;
import ma.youcode.covoiturage.repository.PassagerRepository;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import ma.youcode.covoiturage.service.AuthService;
import ma.youcode.covoiturage.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final ConducteurRepository conducteurRepository;
    private final PassagerRepository passagerRepository;
    private final ConducteurMapper conducteurMapper;
    private final PassagerMapper passagerMapper;
    private final PasswordEncoder passwordEncoder;

    // NEW DEPENDENCIES
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    @Transactional
    public ConducteurResponseDTO registerConducteur(
            ConducteurRegisterRequestDTO dto) {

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
    public PassagerResponseDTO registerPassager(
            PassagerRegisterRequestDTO dto) {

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
    public LoginResponseDTO login(LoginRequestDTO dto) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                dto.email(),
                                dto.password()
                        )
                );

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        String accessToken = jwtService.generateToken(userDetails);

        return new LoginResponseDTO(accessToken, "Bearer");
    }
}