package fr.nowone.francegeoapi.domain.ports.secondary;

import fr.nowone.francegeoapi.domain.model.FavouriteCommune;

import java.util.List;
import java.util.UUID;

public interface FavouriteCommuneSecondaryPort {
    List<FavouriteCommune> findAllByUser_Id(UUID user_id);
    void save(FavouriteCommune favourite);
    void deleteByUserAndCommuneCode(UUID user_id, String communeCode);
    boolean existByUserAndCommune(UUID user_id, String communeCode);
}
