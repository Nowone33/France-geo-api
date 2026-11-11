package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.domain.ports.secondary.UserSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.UserEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.UserRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.UserMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class UserAdapter implements UserSecondaryPort {

    private final UserRepository userRepository;
    private final UserMapper mapper;

    public UserAdapter(UserRepository userRepository, UserMapper mapper) {
        this.userRepository = userRepository;
        this.mapper = mapper;

    }
    @Override
    @Transactional
    public Optional<UserMetier> findByEmail(String email) {
        Optional<UserEntity> userEntity = userRepository.findByEmail(email);
        return userEntity.map(mapper::toDomain);
    }
    @Override
    @Transactional
    public Optional<UserMetier> findById(UUID userId) {
        Optional<UserEntity> userEntity = userRepository.findById(userId);
        return userEntity.map(mapper::toDomain);
    }

    @Override
    @Transactional
    public Boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    @Transactional
    public void save(UserMetier userMetier) {
        UserEntity userEntity = mapper.toEntity(userMetier);
        userRepository.save(userEntity);
    }

    @Override
    @Transactional
    public void delete(UserMetier userMetier) {
        UserEntity userEntity = mapper.toEntity(userMetier);
        userRepository.deleteById(userEntity.getId());
    }


}
