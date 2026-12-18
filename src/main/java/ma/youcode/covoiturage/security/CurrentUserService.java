package ma.youcode.covoiturage.security;

import lombok.RequiredArgsConstructor;
import ma.youcode.covoiturage.entity.Conducteur;
import ma.youcode.covoiturage.entity.Passager;
import ma.youcode.covoiturage.entity.Utilisateur;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;

    public Conducteur getConducteurConnecte(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        if (utilisateur.getConducteur() == null) {
            throw new ForbiddenException("Aucun profil conducteur associé à cet utilisateur");
        }
        return utilisateur.getConducteur();
    }

    public Long getPassagerConnecteId(String email) {
        return getPassagerConnecte(email).getId();
    }

    public Passager getPassagerConnecte(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        if (utilisateur.getPassager() == null) {
            throw new ForbiddenException("Aucun profil passager associé à cet utilisateur");
        }
        return utilisateur.getPassager();
    }
}
