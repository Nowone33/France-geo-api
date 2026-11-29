package fr.nowone.francegeoapi.infrastructure.mapper;

import fr.nowone.francegeoapi.domain.model.FavouriteCommune;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.FavouriteCommuneEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {UserMapper.class})
public interface FavouriteMapper {

    @Mapping(target = "user", source = "userMetier")
    FavouriteCommuneEntity toEntity(FavouriteCommune domain);
    @Mapping(target = "userMetier", source = "user")
    FavouriteCommune toDomain(FavouriteCommuneEntity entity);
}
