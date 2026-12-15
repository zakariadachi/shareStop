
package ma.youcode.covoiturage.service.impl;

import lombok.extern.slf4j.Slf4j;
import ma.youcode.covoiturage.dto.VehiculeRequestDTO;
import ma.youcode.covoiturage.dto.VehiculeResponseDTO;
import ma.youcode.covoiturage.entity.Conducteur;
import ma.youcode.covoiturage.entity.Vehicule;
import ma.youcode.covoiturage.exception.BusinessRuleException;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.mapper.VehiculeMapper;
import ma.youcode.covoiturage.repository.ConducteurRepository;
import ma.youcode.covoiturage.repository.TrajetRepository;
import ma.youcode.covoiturage.repository.VehiculeRepository;
import ma.youcode.covoiturage.security.CurrentUserService;
import ma.youcode.covoiturage.security.SecurityUtils;
import ma.youcode.covoiturage.service.VehiculeService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@Transactional
public class VehiculeServiceImpl implements VehiculeService {

    private final VehiculeRepository vehiculeRepository;
    private final ConducteurRepository conducteurRepository;
    private final TrajetRepository trajetRepository;
    private final VehiculeMapper vehiculeMapper;
    private final CurrentUserService currentUserService;

    public VehiculeServiceImpl(
            VehiculeRepository vehiculeRepository,
            ConducteurRepository conducteurRepository,
            TrajetRepository trajetRepository,
            VehiculeMapper vehiculeMapper,
            CurrentUserService currentUserService
    ) {
        this.vehiculeRepository = vehiculeRepository;
        this.conducteurRepository = conducteurRepository;
        this.trajetRepository = trajetRepository;
        this.vehiculeMapper = vehiculeMapper;
        this.currentUserService = currentUserService;
    }

    @Override
    public VehiculeResponseDTO creerVehicule(VehiculeRequestDTO dto) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        Conducteur conducteurConnecte =
                currentUserService.getConducteurConnecte(email);

        if (!conducteurConnecte.getId().equals(dto.conducteurId())) {
            throw new ForbiddenException(
                    "Vous ne pouvez créer un véhicule que pour votre propre profil."
            );
        }

        log.info("Création d'un véhicule immatriculé {} pour le conducteur ID {}",
                dto.immatriculation(), conducteurConnecte.getId());

        Vehicule vehicule = vehiculeMapper.toEntity(dto);
        vehicule.setConducteur(conducteurConnecte);

        VehiculeResponseDTO response =
                vehiculeMapper.toResponseDTO(vehiculeRepository.save(vehicule));

        log.info("Véhicule ID {} créé avec succès", response.id());

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public VehiculeResponseDTO findById(Long id) {
        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Véhicule introuvable avec l'ID {}", id);
                    return new ResourceNotFoundException("Véhicule introuvable");
                });

        verifierProprietaire(vehicule.getConducteur());

        return vehiculeMapper.toResponseDTO(vehicule);
    }

    @Override
    public VehiculeResponseDTO modifierVehicule(Long id, VehiculeRequestDTO dto) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        Conducteur conducteurConnecte =
                currentUserService.getConducteurConnecte(email);

        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Modification impossible : véhicule ID {} introuvable", id);
                    return new ResourceNotFoundException("Véhicule introuvable");
                });

        if (!vehicule.getConducteur().getId().equals(conducteurConnecte.getId())) {
            throw new ForbiddenException(
                    "Vous ne pouvez modifier que vos propres véhicules."
            );
        }

        if (!conducteurConnecte.getId().equals(dto.conducteurId())) {
            throw new ForbiddenException(
                    "Vous ne pouvez pas transférer votre véhicule à un autre conducteur."
            );
        }

        vehiculeMapper.updateEntity(dto, vehicule);
        vehicule.setConducteur(conducteurConnecte);

        log.info("Véhicule ID {} modifié avec succès", id);

        return vehiculeMapper.toResponseDTO(vehiculeRepository.save(vehicule));
    }

    @Override
    public void supprimerVehicule(Long id) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        Conducteur conducteurConnecte =
                currentUserService.getConducteurConnecte(email);

        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));

        if (!vehicule.getConducteur().getId().equals(conducteurConnecte.getId())) {
            throw new ForbiddenException(
                    "Vous ne pouvez supprimer que vos propres véhicules."
            );
        }

        if (trajetRepository.existsByVehiculeId(id)) {
            log.warn("Suppression refusée : le véhicule ID {} est associé à un ou plusieurs trajets", id);
            throw new BusinessRuleException(
                    "Impossible de supprimer un véhicule associé à un ou plusieurs trajets"
            );
        }

        vehiculeRepository.delete(vehicule);

        log.info("Véhicule ID {} supprimé avec succès", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehiculeResponseDTO> findByConducteurId(Long conducteurId) {
        Conducteur conducteur = conducteurRepository.findById(conducteurId)
                .orElseThrow(() -> new ResourceNotFoundException("Conducteur introuvable"));
        verifierProprietaire(conducteur);
        return vehiculeRepository.findByConducteurId(conducteurId)
                .stream()
                .map(vehiculeMapper::toResponseDTO)
                .toList();
    }

    private void verifierProprietaire(Conducteur conducteur) {
        SecurityUtils.getCurrentUserEmail().ifPresent(email -> {
            if (conducteur.getUtilisateur() == null || !email.equals(conducteur.getUtilisateur().getEmail())) {
                log.warn("Accès refusé : {} n'est pas propriétaire du véhicule du conducteur ID {}", email, conducteur.getId());
                throw new ForbiddenException("Vous ne pouvez gérer que vos propres véhicules");
            }
        });
    }
}
