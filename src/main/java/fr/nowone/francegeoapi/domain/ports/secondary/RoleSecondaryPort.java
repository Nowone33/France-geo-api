package fr.nowone.francegeoapi.domain.ports.secondary;

import fr.nowone.francegeoapi.domain.model.Role;

import java.util.Optional;

public interface RoleSecondaryPort {
    Optional<Role> findByName(String name);
}
