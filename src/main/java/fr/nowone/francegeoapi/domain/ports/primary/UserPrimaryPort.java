package fr.nowone.francegeoapi.domain.ports.primary;

import java.util.UUID;

public interface UserPrimaryPort {

    void register(String email, String rawPassword, String firstName, String lastName);

    String login(String email, String rawPassword);

    void deleteAccount(String email);

    void disableAccount(UUID uuid);
}
