package fr.nowone.francegeoapi.infrastructure.mapper;

import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;


@Mapper(componentModel= "spring", uses = {RoleMapper.class})
public interface UserMapper {

     @Mapping(target = "password", source = "passwordHash")
     @Mapping(target = "created", source= "createdAt")
     @Mapping(target = "updated", source = "updatedAt")
     @Mapping(target = "enabled", source = "enabled")
     UserMetier toDomain(UserEntity entity);

     @Mapping(target = "passwordHash", source = "password")
     @Mapping(target = "createdAt", source= "created")
     @Mapping(target = "updatedAt", source = "updated")
     UserEntity toEntity(UserMetier domain);
}

