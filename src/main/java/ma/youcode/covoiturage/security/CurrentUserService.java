
package ma.youcode.covoiturage.security;

import lombok.RequiredArgsConstructor;
import ma.youcode.covoiturage.entity.Conducteur;
import ma.youcode.covoiturage.entity.Passager;
import ma.youcode.covoiturage.entity.Role;
import ma.youcode.covoiturage.entity.Utilisateur;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;

    public Conducteur getConducteurConnecte(String email) {

        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Utilisateur introuvable")
                );

        if (utilisateur.getRole() != Role.CONDUCTEUR
                || utilisateur.getConducteur() == null) {
            throw new ForbiddenException(
                    "Vous n'avez pas accès au profil conducteur."
            );
        }

        return utilisateur.getConducteur();
    }

    public Passager getPassagerConnecte(String email) {

        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Utilisateur introuvable")
                );

        if (utilisateur.getRole() != Role.PASSAGER
                || utilisateur.getPassager() == null) {
            throw new ForbiddenException(
                    "Vous n'avez pas accès au profil passager."
            );
        }

        return utilisateur.getPassager();
    }
}
