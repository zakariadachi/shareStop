package ma.youcode.covoiturage.security;

import ma.youcode.covoiturage.entity.Passager;
import ma.youcode.covoiturage.entity.Utilisateur;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {
    private static final String EMAIL = "salma@test.ma";

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private CurrentUserService service;

    @Test
    void getPassagerConnecteId_retourneIdDuProfil() {
        Passager passager = new Passager();
        passager.setId(42L);
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setPassager(passager);
        when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));

        assertThat(service.getPassagerConnecteId(EMAIL)).isEqualTo(42L);
    }

    @Test
    void getPassagerConnecteId_utilisateurIntrouvable() {
        when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPassagerConnecteId(EMAIL))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Utilisateur introuvable");
    }

    @Test
    void getPassagerConnecteId_sansProfilPassager() {
        when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(new Utilisateur()));

        assertThatThrownBy(() -> service.getPassagerConnecteId(EMAIL))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Aucun profil passager associé à cet utilisateur");
    }
}
