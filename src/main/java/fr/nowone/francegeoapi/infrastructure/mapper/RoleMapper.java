package fr.nowone.francegeoapi.infrastructure.mapper;

import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.RoleEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RoleMapper {
    RoleEntity toEntity(Role domain);
    Role toDomain(RoleEntity entity);
}
