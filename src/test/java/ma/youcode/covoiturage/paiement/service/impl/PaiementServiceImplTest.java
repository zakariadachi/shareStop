package ma.youcode.covoiturage.paiement.service.impl;

import ma.youcode.covoiturage.dto.ReservationResponseDTO;
import ma.youcode.covoiturage.entity.StatutReservation;
import ma.youcode.covoiturage.exception.BusinessRuleException;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.paiement.dto.request.PaiementRequest;
import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import ma.youcode.covoiturage.paiement.entity.Paiement;
import ma.youcode.covoiturage.paiement.enums.ModePaiement;
import ma.youcode.covoiturage.paiement.enums.StatutPaiement;
import ma.youcode.covoiturage.paiement.mapper.PaiementMapper;
import ma.youcode.covoiturage.paiement.repository.PaiementRepository;
import ma.youcode.covoiturage.security.CurrentUserService;
import ma.youcode.covoiturage.service.ReservationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaiementServiceImplTest {

    @Mock
    private PaiementRepository paiementRepository;

    @Mock
    private PaiementMapper paiementMapper;

    @Mock
    private ReservationService reservationService;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private PaiementServiceImpl paiementService;

    private static final Long SALMA_ID = 1L;
    private static final Long IMANE_ID = 2L;
    private ReservationResponseDTO reservationConfirmee;
    private ReservationResponseDTO reservationAnnulee;

    @BeforeEach
    void setUp() {
        reservationConfirmee = new ReservationResponseDTO(
                10L, 1, new BigDecimal("50.0"), LocalDateTime.now(),
                StatutReservation.CONFIRMEE, 1L, 100L, 1L, "Settat", 2L, "Marrakech"
        );

        reservationAnnulee = new ReservationResponseDTO(
                11L, 2, new BigDecimal("160.00"), LocalDateTime.now(),
                StatutReservation.ANNULEE, 1L, 101L, 1L, "Casablanca", 2L, "Marrakech"
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("salma@test.ma", null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Paiement nominal d'une réservation CONFIRMEE : montant arrondi à 2 décimales et statut PAYE")
    void payer_Succes() {
        PaiementRequest request = new PaiementRequest(10L, ModePaiement.CARTE);

        when(reservationService.trouverParId(10L)).thenReturn(reservationConfirmee);
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(paiementRepository.existsByReservationIdAndStatut(10L, StatutPaiement.PAYE)).thenReturn(false);

        Paiement saved = Paiement.builder()
                .id(1L)
                .reservationId(10L)
                .montant(new BigDecimal("50.00"))
                .mode(ModePaiement.CARTE)
                .statut(StatutPaiement.PAYE)
                .datePaiement(LocalDateTime.now())
                .build();

        PaiementResponse expected = new PaiementResponse(
                1L, 10L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE, saved.getDatePaiement(), null
        );

        when(paiementRepository.save(any(Paiement.class))).thenReturn(saved);
        when(paiementMapper.toResponse(saved)).thenReturn(expected);

        PaiementResponse result = paiementService.payer(request);

        assertThat(result).isNotNull();
        assertThat(result.montant()).isEqualByComparingTo("50.00");
        assertThat(result.montant().scale()).isEqualTo(2);
        assertThat(result.statut()).isEqualTo(StatutPaiement.PAYE);
        assertThat(result.mode()).isEqualTo(ModePaiement.CARTE);

        ArgumentCaptor<Paiement> captor = ArgumentCaptor.forClass(Paiement.class);
        verify(paiementRepository).save(captor.capture());
        assertThat(captor.getValue().getMontant()).isEqualTo(new BigDecimal("50.00"));
        assertThat(captor.getValue().getStatut()).isEqualTo(StatutPaiement.PAYE);
    }

    @Test
    @DisplayName("Échec paiement : réservation inexistante (404)")
    void payer_ReservationInexistante_ResourceNotFound() {
        PaiementRequest request = new PaiementRequest(999L, ModePaiement.ESPECES);
        when(reservationService.trouverParId(999L))
                .thenThrow(new ResourceNotFoundException("Reservation introuvable"));

        assertThatThrownBy(() -> paiementService.payer(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(paiementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Échec paiement : passager non propriétaire de la réservation (403)")
    void payer_AutrePassager_Forbidden() {
        PaiementRequest request = new PaiementRequest(10L, ModePaiement.CARTE);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("imane@test.ma", null, List.of())
        );

        when(reservationService.trouverParId(10L)).thenReturn(reservationConfirmee);
        when(currentUserService.getPassagerConnecteId("imane@test.ma")).thenReturn(IMANE_ID);

        assertThatThrownBy(() -> paiementService.payer(request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("vos propres réservations");

        verify(paiementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Échec paiement : réservation déjà ANNULEE (409)")
    void payer_ReservationAnnulee_Conflict() {
        PaiementRequest request = new PaiementRequest(11L, ModePaiement.CARTE);

        when(reservationService.trouverParId(11L)).thenReturn(reservationAnnulee);
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);

        assertThatThrownBy(() -> paiementService.payer(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("réservation confirmée");

        verify(paiementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Échec paiement : réservation déjà payée (409)")
    void payer_DejaPayee_Conflict() {
        PaiementRequest request = new PaiementRequest(10L, ModePaiement.ESPECES);

        when(reservationService.trouverParId(10L)).thenReturn(reservationConfirmee);
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(paiementRepository.existsByReservationIdAndStatut(10L, StatutPaiement.PAYE)).thenReturn(true);

        assertThatThrownBy(() -> paiementService.payer(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("déjà été payée");

        verify(paiementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Consultation nominale d'un paiement par son propriétaire")
    void trouverParId_Succes() {
        Paiement paiement = Paiement.builder()
                .id(1L)
                .reservationId(10L)
                .montant(new BigDecimal("50.00"))
                .mode(ModePaiement.CARTE)
                .statut(StatutPaiement.PAYE)
                .datePaiement(LocalDateTime.now())
                .build();

        PaiementResponse response = new PaiementResponse(
                1L, 10L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE, paiement.getDatePaiement(), null
        );

        when(paiementRepository.findById(1L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParId(10L)).thenReturn(reservationConfirmee);
        when(paiementMapper.toResponse(paiement)).thenReturn(response);

        PaiementResponse result = paiementService.trouverParId(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.reservationId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Échec consultation : paiement introuvable (404)")
    void trouverParId_Inexistant_ResourceNotFound() {
        when(paiementRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paiementService.trouverParId(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Paiement introuvable");
    }

    @Test
    @DisplayName("Échec consultation : paiement appartenant à un autre passager (403)")
    void trouverParId_AutrePassager_Forbidden() {
        Paiement paiement = Paiement.builder()
                .id(1L)
                .reservationId(10L)
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("imane@test.ma", null, List.of())
        );

        when(paiementRepository.findById(1L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("imane@test.ma")).thenReturn(IMANE_ID);
        when(reservationService.trouverParId(10L)).thenReturn(reservationConfirmee);

        assertThatThrownBy(() -> paiementService.trouverParId(1L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("vos propres paiements");
    }

    @Test
    @DisplayName("Lister mes paiements avec pagination")
    void trouverMesPaiements_AvecReservations_RetournePage() {
        Pageable pageable = PageRequest.of(0, 10);
        Paiement paiement = Paiement.builder()
                .id(1L)
                .reservationId(10L)
                .montant(new BigDecimal("50.00"))
                .mode(ModePaiement.CARTE)
                .statut(StatutPaiement.PAYE)
                .datePaiement(LocalDateTime.now())
                .build();
        PaiementResponse response = new PaiementResponse(
                1L, 10L, new BigDecimal("50.00"), ModePaiement.CARTE, StatutPaiement.PAYE, paiement.getDatePaiement(), null
        );

        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParPassager(1L)).thenReturn(List.of(reservationConfirmee));
        when(paiementRepository.findAllByReservationIdIn(List.of(10L), pageable))
                .thenReturn(new PageImpl<>(List.of(paiement), pageable, 1));
        when(paiementMapper.toResponse(paiement)).thenReturn(response);

        Page<PaiementResponse> page = paiementService.trouverMesPaiements(pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Lister mes paiements quand le passager n'a aucune réservation retourne une page vide")
    void trouverMesPaiements_SansReservations_RetournePageVide() {
        Pageable pageable = PageRequest.of(0, 10);

        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParPassager(1L)).thenReturn(List.of());

        Page<PaiementResponse> page = paiementService.trouverMesPaiements(pageable);

        assertThat(page).isEmpty();
        verify(paiementRepository, never()).findAllByReservationIdIn(anyList(), any());
    }

    @Test
    @DisplayName("Remboursement nominal : réservation ANNULEE et paiement PAYE passe à REMBOURSE")
    void rembourser_Succes() {
        Paiement paiement = Paiement.builder()
                .id(2L)
                .reservationId(11L)
                .montant(new BigDecimal("160.00"))
                .mode(ModePaiement.CARTE)
                .statut(StatutPaiement.PAYE)
                .datePaiement(LocalDateTime.now().minusHours(23))
                .build();

        when(paiementRepository.findById(2L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParId(11L)).thenReturn(reservationAnnulee);
        when(paiementRepository.save(paiement)).thenReturn(paiement);

        PaiementResponse response = new PaiementResponse(
                2L, 11L, new BigDecimal("160.00"), ModePaiement.CARTE, StatutPaiement.REMBOURSE,
                paiement.getDatePaiement(), LocalDateTime.now()
        );
        when(paiementMapper.toResponse(paiement)).thenReturn(response);

        PaiementResponse result = paiementService.rembourser(2L);

        assertThat(result.statut()).isEqualTo(StatutPaiement.REMBOURSE);
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.REMBOURSE);
        assertThat(paiement.getDateRemboursement()).isNotNull();
        verify(paiementRepository).save(paiement);
    }

    @Test
    @DisplayName("Échec remboursement : paiement introuvable (404)")
    void rembourser_PaiementInexistant_ResourceNotFound() {
        when(paiementRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paiementService.rembourser(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Échec remboursement : passager non propriétaire (403)")
    void rembourser_AutrePassager_Forbidden() {
        Paiement paiement = Paiement.builder()
                .id(2L)
                .reservationId(11L)
                .statut(StatutPaiement.PAYE)
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("imane@test.ma", null, List.of())
        );

        when(paiementRepository.findById(2L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("imane@test.ma")).thenReturn(IMANE_ID);
        when(reservationService.trouverParId(11L)).thenReturn(reservationAnnulee);

        assertThatThrownBy(() -> paiementService.rembourser(2L))
                .isInstanceOf(ForbiddenException.class);

        verify(paiementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Échec remboursement : réservation toujours CONFIRMEE (409)")
    void rembourser_ReservationToujoursConfirmee_Conflict() {
        Paiement paiement = Paiement.builder()
                .id(1L)
                .reservationId(10L)
                .statut(StatutPaiement.PAYE)
                .build();

        when(paiementRepository.findById(1L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParId(10L)).thenReturn(reservationConfirmee);

        assertThatThrownBy(() -> paiementService.rembourser(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("réservation est annulée");

        verify(paiementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Échec remboursement : paiement déjà REMBOURSE (409)")
    void rembourser_DejaRembourse_Conflict() {
        Paiement paiement = Paiement.builder()
                .id(2L)
                .reservationId(11L)
                .statut(StatutPaiement.REMBOURSE)
                .build();

        when(paiementRepository.findById(2L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParId(11L)).thenReturn(reservationAnnulee);

        assertThatThrownBy(() -> paiementService.rembourser(2L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("statut PAYE");

        verify(paiementRepository, never()).save(any());
    }

    @Test
    void rembourser_DelaiDe24HeuresDepasse_Conflict() {
        Paiement paiement = Paiement.builder()
                .id(2L)
                .reservationId(11L)
                .statut(StatutPaiement.PAYE)
                .datePaiement(LocalDateTime.now().minusHours(25))
                .build();

        when(paiementRepository.findById(2L)).thenReturn(Optional.of(paiement));
        when(currentUserService.getPassagerConnecteId("salma@test.ma")).thenReturn(SALMA_ID);
        when(reservationService.trouverParId(11L)).thenReturn(reservationAnnulee);

        assertThatThrownBy(() -> paiementService.rembourser(2L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("24 h");

        verify(paiementRepository, never()).save(any());
    }
}
