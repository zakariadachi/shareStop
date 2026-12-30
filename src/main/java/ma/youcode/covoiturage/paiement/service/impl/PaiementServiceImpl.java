package ma.youcode.covoiturage.paiement.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.covoiturage.dto.ReservationResponseDTO;
import ma.youcode.covoiturage.entity.StatutReservation;
import ma.youcode.covoiturage.exception.BusinessRuleException;
import ma.youcode.covoiturage.exception.ForbiddenException;
import ma.youcode.covoiturage.exception.ResourceNotFoundException;
import ma.youcode.covoiturage.paiement.dto.request.PaiementRequest;
import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import ma.youcode.covoiturage.paiement.entity.Paiement;
import ma.youcode.covoiturage.paiement.enums.StatutPaiement;
import ma.youcode.covoiturage.paiement.mapper.PaiementMapper;
import ma.youcode.covoiturage.paiement.repository.PaiementRepository;
import ma.youcode.covoiturage.paiement.service.PaiementService;
import ma.youcode.covoiturage.security.CurrentUserService;
import ma.youcode.covoiturage.service.ReservationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaiementServiceImpl implements PaiementService {

    private final PaiementRepository paiementRepository;
    private final PaiementMapper paiementMapper;
    private final ReservationService reservationService;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public PaiementResponse payer(PaiementRequest request) {

        ReservationResponseDTO reservation = reservationService.trouverParId(request.reservationId());

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Long passagerId = currentUserService.getPassagerConnecteId(email);

        if (!passagerId.equals(reservation.passagerId())) {
            log.warn("Paiement refusé : passager {} tente de payer la réservation ID {}", passagerId, request.reservationId());
            throw new ForbiddenException("Vous ne pouvez payer que vos propres réservations");
        }

        if (reservation.statut() != StatutReservation.CONFIRMEE) {
            log.warn("Paiement refusé : réservation ID {} non confirmée (statut={})", request.reservationId(), reservation.statut());
            throw new BusinessRuleException("Le paiement est possible uniquement pour une réservation confirmée");
        }

        if (paiementRepository.existsByReservationIdAndStatut(request.reservationId(), StatutPaiement.PAYE)) {
            log.warn("Paiement refusé : réservation ID {} déjà payée", request.reservationId());
            throw new BusinessRuleException("Cette réservation a déjà été payée");
        }

        BigDecimal montant = reservation.montantTotal().setScale(2, java.math.RoundingMode.HALF_UP);

        Paiement paiement = Paiement.builder()
                .reservationId(request.reservationId())
                .montant(montant)
                .mode(request.mode())
                .statut(StatutPaiement.PAYE)
                .datePaiement(LocalDateTime.now())
                .build();

        Paiement saved = paiementRepository.save(paiement);
        log.info("Paiement ID {} créé pour la réservation ID {} (montant: {} DH)", saved.getId(), request.reservationId(), montant);

        return paiementMapper.toResponse(saved);
    }

    @Override
    public PaiementResponse trouverParId(Long id) {

        Paiement paiement = paiementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement introuvable"));

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Long passagerId = currentUserService.getPassagerConnecteId(email);

        ReservationResponseDTO reservation = reservationService.trouverParId(paiement.getReservationId());

        if (!passagerId.equals(reservation.passagerId())) {
            log.warn("Accès refusé : passager {} tente de consulter le paiement ID {}", passagerId, id);
            throw new ForbiddenException("Vous ne pouvez consulter que vos propres paiements");
        }

        return paiementMapper.toResponse(paiement);
    }

    @Override
    public Page<PaiementResponse> trouverMesPaiements(Pageable pageable) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Long passagerId = currentUserService.getPassagerConnecteId(email);

        List<Long> reservationIds = reservationService.trouverParPassager(passagerId)
                .stream()
                .map(ReservationResponseDTO::id)
                .toList();

        if (reservationIds.isEmpty()) {
            return Page.empty(pageable);
        }

        return paiementRepository.findAllByReservationIdIn(reservationIds, pageable)
                .map(paiementMapper::toResponse);
    }

    @Override
    @Transactional
    public PaiementResponse rembourser(Long paiementId) {

        Paiement paiement = paiementRepository.findById(paiementId)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement introuvable"));

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Long passagerId = currentUserService.getPassagerConnecteId(email);

        ReservationResponseDTO reservation = reservationService.trouverParId(paiement.getReservationId());

        if (!passagerId.equals(reservation.passagerId())) {
            log.warn("Remboursement refusé : passager {} tente de rembourser le paiement ID {}", passagerId, paiementId);
            throw new ForbiddenException("Vous ne pouvez rembourser que vos propres paiements");
        }

        if (reservation.statut() != StatutReservation.ANNULEE) {
            log.warn("Remboursement refusé : réservation ID {} non annulée (statut={})", paiement.getReservationId(), reservation.statut());
            throw new BusinessRuleException("Le remboursement est possible uniquement si la réservation est annulée");
        }

        if (paiement.getStatut() != StatutPaiement.PAYE) {
            log.warn("Remboursement refusé : paiement ID {} non payé (statut={})", paiementId, paiement.getStatut());
            throw new BusinessRuleException("Seul un paiement avec le statut PAYE peut être remboursé");
        }

        if (LocalDateTime.now().isAfter(paiement.getDatePaiement().plusHours(24))) {
            throw new BusinessRuleException(" le paiement est depasse 24 h");
        }

        paiement.setStatut(StatutPaiement.REMBOURSE);
        paiement.setDateRemboursement(LocalDateTime.now());

        Paiement saved = paiementRepository.save(paiement);
        log.info("Paiement ID {} remboursé pour la réservation ID {}", paiementId, paiement.getReservationId());

        return paiementMapper.toResponse(saved);
    }
}
