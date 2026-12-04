
package ma.youcode.covoiturage.security;

import lombok.RequiredArgsConstructor;
import ma.youcode.covoiturage.entity.Utilisateur;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException{
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email).orElseThrow(()-> new UsernameNotFoundException("utilisateur introuvable"));

        return User.builder().username(utilisateur.getEmail())
                .password(utilisateur.getPassword())
                .roles(utilisateur.getRole().name()).build();
    }

}
