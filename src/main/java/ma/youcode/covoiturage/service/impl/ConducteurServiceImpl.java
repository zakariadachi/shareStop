package ma.youcode.covoiturage.service.impl;


import ma.youcode.covoiturage.dto.ConducteurRequestDTO;
import ma.youcode.covoiturage.dto.ConducteurResponseDTO;
import ma.youcode.covoiturage.entity.Conducteur;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.mapper.ConducteurMapper;
import ma.youcode.covoiturage.repository.ConducteurRepository;
import ma.youcode.covoiturage.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.covoiturage.security.CurrentUserService;
import ma.youcode.covoiturage.service.ConducteurService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@Transactional(readOnly = true)
public class ConducteurServiceImpl implements ConducteurService {

    private final ConducteurRepository conducteurRepository;
    private final ConducteurMapper conducteurMapper;
    private final CurrentUserService currentUserService;

    public ConducteurServiceImpl(
            ConducteurRepository conducteurRepository,
            ConducteurMapper conducteurMapper,
            CurrentUserService currentUserService
    ){
        this.conducteurRepository = conducteurRepository;
        this.conducteurMapper = conducteurMapper;
        this.currentUserService = currentUserService;
    }

    @Override
    public ConducteurResponseDTO findById(Long id) throws ResourceNotFoundException {
        Conducteur conducteur = conducteurRepository.findById(id).orElseThrow(() -> {
            log.warn("Conducteur introuvable avec l'ID: {}", id);
            return new ResourceNotFoundException("Conducteur introuvable");
        });
        return conducteurMapper.toResponseDTO(conducteur);
    }

    @Override
    public List<ConducteurResponseDTO> findAll() {
        return conducteurRepository.findAll()
                .stream()
                .map(conducteurMapper::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public ConducteurResponseDTO modifierConducteur(
            Long id,
            ConducteurRequestDTO dto
    ) {
        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        Conducteur conducteurConnecte =
                currentUserService.getConducteurConnecte(email);

        if (!conducteurConnecte.getId().equals(id)) {
            throw new ForbiddenException(
                    "Vous ne pouvez modifier que votre propre profil."
            );
        }

        Conducteur conducteur = conducteurRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Conducteur introuvable")
                );

        SecurityUtils.getCurrentUserEmail().ifPresent(email -> {
            if (conducteur.getUtilisateur() == null || !email.equals(conducteur.getUtilisateur().getEmail())) {
                log.warn("Modification refusée : {} tente de modifier le conducteur ID {}", email, id);
                throw new ForbiddenException("Vous ne pouvez modifier que votre propre profil");
            }
        });

        conducteurMapper.updateEntity(dto, conducteur);

        Conducteur modifie = conducteurRepository.save(conducteur);

        log.info("Conducteur ID {} modifié avec succès", id);

        return conducteurMapper.toResponseDTO(modifie);
    }

    @Override
    public List<ConducteurResponseDTO> rechercher(String query) {
        return conducteurRepository.findByNomContainingIgnoreCaseOrUtilisateur_EmailContainingIgnoreCase(query, query)
                .stream()
                .map(conducteurMapper::toResponseDTO)
                .toList();
    }
}
