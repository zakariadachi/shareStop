package ma.youcode.covoiturage.paiement.mapper;

import ma.youcode.covoiturage.paiement.dto.response.PaiementResponse;
import ma.youcode.covoiturage.paiement.entity.Paiement;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaiementMapper {

    PaiementResponse toResponse(Paiement paiement);
}