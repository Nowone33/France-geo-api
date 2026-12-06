package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.domain.ports.secondary.RoleSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.RoleEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.RoleRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.RoleMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class RoleAdapter implements RoleSecondaryPort {

    private final RoleRepository repository;
    private final RoleMapper mapper;

    public RoleAdapter(RoleRepository repository, RoleMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public Optional<Role> findByName(String name) {
        Optional<RoleEntity> entity = repository.findByName(name);
        return entity.map(mapper::toDomain);
    }
}
