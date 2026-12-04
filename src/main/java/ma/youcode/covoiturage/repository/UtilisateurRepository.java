package ma.youcode.covoiturage.repository;

import ma.youcode.covoiturage.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long>{
    Optional<Utilisateur> findByEmail(String email);
    Boolean existsByEmail(String email);

}
