package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.FavouriteCommune;
import fr.nowone.francegeoapi.domain.model.ImmutableFavouriteCommune;
import fr.nowone.francegeoapi.domain.model.ImmutableRole;
import fr.nowone.francegeoapi.domain.model.ImmutableUserMetier;
import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.FavouriteCommuneEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.UserEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.FavouriteCommuneRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.FavouriteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavouriteCommuneAdapterTest {

    @Mock
    private FavouriteCommuneRepository repository;

    @Mock
    private FavouriteMapper mapper;

    @InjectMocks
    private FavouriteCommuneAdapter adapter;

    private UUID userId;
    private UUID favouriteId;
    private UserEntity userEntity;
    private FavouriteCommuneEntity favouriteEntity;
    private FavouriteCommune favouriteDomain;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        favouriteId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        Role role = ImmutableRole.builder()
                .id(1L)
                .name("ROLE_USER")
                .build();

        userEntity = new UserEntity();
        userEntity.setId(userId);
        userEntity.setEmail("test@example.com");
        userEntity.setPasswordHash("hashedPassword");
        userEntity.setFirstName("Jean");
        userEntity.setLastName("Dupont");
        userEntity.setEnabled(true);
        userEntity.setCreatedAt(now);

        UserMetier userDomain = ImmutableUserMetier.builder()
                .id(userId)
                .email("test@example.com")
                .password("hashedPassword")
                .firstName("Jean")
                .lastName("Dupont")
                .enabled(true)
                .roles(Set.of(role))
                .created(now)
                .build();

        favouriteEntity = new FavouriteCommuneEntity();
        favouriteEntity.setId(favouriteId);
        favouriteEntity.setUser(userEntity);
        favouriteEntity.setCommuneCode("17000");
        favouriteEntity.setAddedAt(now);

        favouriteDomain = ImmutableFavouriteCommune.builder()
                .id(favouriteId)
                .userMetier(userDomain)
                .communeCode("17000")
                .addedAt(now)
                .build();
    }

    @Nested
    @DisplayName("Méthodes de requêtage (Queries)")
    class QueryTests {

        @Test
        @DisplayName("findAllByUser_Id - Should return mapped favourites when entities exist")
        void findAllByUserId_ShouldReturnMappedList_WhenEntitiesExist() {
            // Given
            when(repository.findAllByUser_Id(userId)).thenReturn(List.of(favouriteEntity));
            when(mapper.toDomain(favouriteEntity)).thenReturn(favouriteDomain);

            // When
            List<FavouriteCommune> results = adapter.findAllByUser_Id(userId);

            // Then
            assertThat(results).hasSize(1).containsExactly(favouriteDomain);
            verify(repository, times(1)).findAllByUser_Id(userId);
            verify(mapper, times(1)).toDomain(favouriteEntity);
        }

        @Test
        @DisplayName("findAllByUser_Id - Should return empty list when user has no favourites")
        void findAllByUserId_ShouldReturnEmptyList_WhenNoEntitiesFound() {
            // Given
            when(repository.findAllByUser_Id(userId)).thenReturn(List.of());

            // When
            List<FavouriteCommune> results = adapter.findAllByUser_Id(userId);

            // Then
            assertThat(results).isEmpty();
            verify(repository, times(1)).findAllByUser_Id(userId);
            verifyNoInteractions(mapper);
        }

        @Test
        @DisplayName("existByUserAndCommune - Should return true when favourite exists")
        void existByUserAndCommune_ShouldReturnTrue_WhenExists() {
            // Given
            String communeCode = "17000";
            when(repository.existsByUser_IdAndCommuneCode(userId, communeCode)).thenReturn(true);

            // When
            boolean exists = adapter.existByUserAndCommune(userId, communeCode);

            // Then
            assertThat(exists).isTrue();
            verify(repository, times(1)).existsByUser_IdAndCommuneCode(userId, communeCode);
            verifyNoInteractions(mapper);
        }

        @Test
        @DisplayName("existByUserAndCommune - Should return false when favourite does not exist")
        void existByUserAndCommune_ShouldReturnFalse_WhenNotExists() {
            // Given
            String communeCode = "86194";
            when(repository.existsByUser_IdAndCommuneCode(userId, communeCode)).thenReturn(false);

            // When
            boolean exists = adapter.existByUserAndCommune(userId, communeCode);

            // Then
            assertThat(exists).isFalse();
            verify(repository, times(1)).existsByUser_IdAndCommuneCode(userId, communeCode);
            verifyNoInteractions(mapper);
        }
    }

    @Nested
    @DisplayName("Méthodes de persistance (Commands)")
    class CommandTests {

        @Test
        @DisplayName("save - Should map FavouriteCommune to entity and save via repository")
        void save_ShouldMapAndSaveEntity() {
            // Given
            ArgumentCaptor<FavouriteCommuneEntity> entityCaptor = ArgumentCaptor.forClass(FavouriteCommuneEntity.class);
            when(mapper.toEntity(favouriteDomain)).thenReturn(favouriteEntity);

            // When
            adapter.save(favouriteDomain);

            // Then
            verify(mapper, times(1)).toEntity(favouriteDomain);
            verify(repository, times(1)).save(entityCaptor.capture());

            FavouriteCommuneEntity savedEntity = entityCaptor.getValue();
            assertThat(savedEntity).isEqualTo(favouriteEntity);
            assertThat(savedEntity.getId()).isEqualTo(favouriteId);
            assertThat(savedEntity.getCommuneCode()).isEqualTo("17000");
            assertThat(savedEntity.getUser()).isEqualTo(userEntity);
        }

        @Test
        @DisplayName("deleteByUserAndCommuneCode - Should delegate deletion to repository")
        void deleteByUserAndCommuneCode_ShouldCallRepository() {
            // Given
            String communeCode = "17000";

            // When
            adapter.deleteByUserAndCommuneCode(userId, communeCode);

            // Then
            verify(repository, times(1)).deleteByUser_IdAndCommuneCode(userId, communeCode);
            verifyNoInteractions(mapper);
        }
    }
}
