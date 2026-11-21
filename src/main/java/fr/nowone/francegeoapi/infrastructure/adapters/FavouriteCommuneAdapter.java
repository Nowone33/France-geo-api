package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.FavouriteCommune;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.domain.ports.secondary.FavouriteCommuneSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.FavouriteCommuneEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.UserEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.FavouriteCommuneRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.FavouriteMapper;
import fr.nowone.francegeoapi.infrastructure.mapper.UserMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
public class FavouriteCommuneAdapter implements FavouriteCommuneSecondaryPort {

    private final FavouriteCommuneRepository repository;
    private final FavouriteMapper mapper;

    public FavouriteCommuneAdapter(FavouriteCommuneRepository repository,
                                   FavouriteMapper mapper){
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public List<FavouriteCommune> findAllByUser_Id(UUID user_id) {
        List<FavouriteCommuneEntity> entities = repository.findAllByUser_Id(user_id);
        return entities.stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional
    public void save(FavouriteCommune favourite) {
        FavouriteCommuneEntity entity = mapper.toEntity(favourite);
        repository.save(entity);

    }
    @Override
    public boolean existByUserAndCommune(UUID id, String codeCommune){
        return repository.existsByUser_IdAndCommuneCode(id, codeCommune);
    }

    @Override
    @Transactional
    public void deleteByUserAndCommuneCode(UUID user_id, String communeCode) {
        repository.deleteByUser_IdAndCommuneCode(user_id, communeCode);
    }
}
