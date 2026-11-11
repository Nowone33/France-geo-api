package fr.nowone.francegeoapi.api.mapper;

import fr.nowone.francegeoapi.api.dto.FavouriteCommuneDTO;
import fr.nowone.francegeoapi.domain.model.FavouriteCommune;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FavouriteCommuneDTOMapper {

    FavouriteCommune toDomain(FavouriteCommuneDTO favouriteCommuneDTO);
    FavouriteCommuneDTO toDto(FavouriteCommune favouriteCommune);
}
