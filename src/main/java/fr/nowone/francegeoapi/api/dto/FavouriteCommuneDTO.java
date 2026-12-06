package fr.nowone.francegeoapi.api.dto;


import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import org.immutables.value.Value;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;
import java.util.UUID;

@Value.Immutable
@JsonSerialize(as = ImmutableFavouriteCommuneDTO.class)
@JsonDeserialize(as = ImmutableFavouriteCommuneDTO.class)
public interface FavouriteCommuneDTO {
    @Nullable
    UUID getId();
    UserMetier getUserMetier();
    String getCommuneCode();
    @Nullable
    LocalDateTime getAddedAt();
}
