package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.ImmutableRole;
import fr.nowone.francegeoapi.domain.model.ImmutableUserMetier;
import fr.nowone.francegeoapi.domain.model.ImmutableWeatherAlert;
import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.domain.model.TypeAlert;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.domain.model.WeatherAlert;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.UserEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.WeatherAlertEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.WeatherAlertRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.AlertMapper;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeatherAlertAdapterTest {

    @Mock
    private WeatherAlertRepository repository;

    @Mock
    private AlertMapper mapper;

    @InjectMocks
    private WeatherAlertAdapter adapter;

    private UUID userId;
    private UUID alertId;
    private WeatherAlertEntity alertEntity;
    private WeatherAlert alertDomain;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        alertId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        Role role = ImmutableRole.builder()
                .id(1L)
                .name("ROLE_USER")
                .build();

        UserEntity userEntity = new UserEntity();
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

        alertEntity = new WeatherAlertEntity();
        alertEntity.setId(alertId);
        alertEntity.setUser(userEntity);
        alertEntity.setCommuneCode("17000");
        alertEntity.setTypeAlert(TypeAlert.WIND_SPEED);
        alertEntity.setThresholdValue(50.0);
        alertEntity.setActive(true);

        alertDomain = ImmutableWeatherAlert.builder()
                .id(alertId)
                .user(userDomain)
                .communeCode("17000")
                .typeAlert(TypeAlert.WIND_SPEED)
                .thresholdValue(50.0)
                .isActive(true)
                .build();
    }

    @Nested
    @DisplayName("Méthodes de requêtage (Queries)")
    class QueryTests {

        @Test
        @DisplayName("findByUserIdAndCommuneCodeAndTypeAlert - Should return WeatherAlert when entity exists")
        void findByUserIdAndCommuneCodeAndTypeAlert_ShouldReturnAlert_WhenEntityExists() {
            // Given
            String communeCode = "17000";
            TypeAlert type = TypeAlert.WIND_SPEED;
            when(repository.findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type))
                    .thenReturn(Optional.of(alertEntity));
            when(mapper.toDomain(alertEntity)).thenReturn(alertDomain);

            // When
            Optional<WeatherAlert> result = adapter.findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type);

            // Then
            assertThat(result).isPresent().contains(alertDomain);
            verify(repository, times(1)).findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type);
            verify(mapper, times(1)).toDomain(alertEntity);
        }

        @Test
        @DisplayName("findByUserIdAndCommuneCodeAndTypeAlert - Should return empty Optional when entity does not exist")
        void findByUserIdAndCommuneCodeAndTypeAlert_ShouldReturnEmpty_WhenEntityNotFound() {
            // Given
            String communeCode = "86194";
            TypeAlert type = TypeAlert.SNOW;
            when(repository.findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type))
                    .thenReturn(Optional.empty());

            // When
            Optional<WeatherAlert> result = adapter.findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type);

            // Then
            assertThat(result).isEmpty();
            verify(repository, times(1)).findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type);
            verifyNoInteractions(mapper);
        }
    }

    @Nested
    @DisplayName("Méthodes de persistance (Commands)")
    class CommandTests {

        @Test
        @DisplayName("save - Should map WeatherAlert to entity and save via repository")
        void save_ShouldMapAndSaveEntity() {
            // Given
            ArgumentCaptor<WeatherAlertEntity> entityCaptor = ArgumentCaptor.forClass(WeatherAlertEntity.class);
            when(mapper.toEntity(alertDomain)).thenReturn(alertEntity);

            // When
            adapter.save(alertDomain);

            // Then
            verify(mapper, times(1)).toEntity(alertDomain);
            verify(repository, times(1)).save(entityCaptor.capture());

            WeatherAlertEntity savedEntity = entityCaptor.getValue();
            assertThat(savedEntity).isEqualTo(alertEntity);
            assertThat(savedEntity.getId()).isEqualTo(alertId);
            assertThat(savedEntity.getCommuneCode()).isEqualTo("17000");
            assertThat(savedEntity.getTypeAlert()).isEqualTo(TypeAlert.WIND_SPEED);
            assertThat(savedEntity.getThresholdValue()).isEqualTo(50.0);
            assertThat(savedEntity.isActive()).isTrue();
        }

        @Test
        @DisplayName("delete - Should map WeatherAlert to entity and delete via repository")
        void delete_ShouldMapAndDeleteEntity() {
            // Given
            ArgumentCaptor<WeatherAlertEntity> entityCaptor = ArgumentCaptor.forClass(WeatherAlertEntity.class);
            when(mapper.toEntity(alertDomain)).thenReturn(alertEntity);

            // When
            adapter.delete(alertDomain);

            // Then
            verify(mapper, times(1)).toEntity(alertDomain);
            verify(repository, times(1)).delete(entityCaptor.capture());

            WeatherAlertEntity deletedEntity = entityCaptor.getValue();
            assertThat(deletedEntity).isEqualTo(alertEntity);
            assertThat(deletedEntity.getId()).isEqualTo(alertId);
        }
    }
}
