package fr.nowone.francegeoapi.domain.ports.secondary;

import fr.nowone.francegeoapi.domain.model.UserMetier;

import java.util.Optional;
import java.util.UUID;

public interface UserSecondaryPort {
    Optional<UserMetier> findByEmail(String email);
    Boolean existsByEmail(String email);
    void save(UserMetier userMetier);
    void delete(UserMetier userMetier);
    Optional<UserMetier> findById(UUID userId);
}
