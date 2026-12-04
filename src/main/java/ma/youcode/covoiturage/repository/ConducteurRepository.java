package ma.youcode.covoiturage.repository;

import ma.youcode.covoiturage.entity.Conducteur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConducteurRepository extends JpaRepository<Conducteur, Long>{

    List<Conducteur> findByNomContainingIgnoreCaseOrUtilisateur_EmailContainingIgnoreCase(String nom, String email);}
