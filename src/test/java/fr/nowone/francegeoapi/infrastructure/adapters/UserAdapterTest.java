package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.ImmutableRole;
import fr.nowone.francegeoapi.domain.model.ImmutableUserMetier;
import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.UserEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.UserRepository;

import fr.nowone.francegeoapi.infrastructure.mapper.UserMapper;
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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class UserAdapterTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper mapper;

    @InjectMocks
    private UserAdapter userAdapter;

    private UUID userId;
    private UserEntity userEntity;
    private UserMetier userDomain;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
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

        userDomain = ImmutableUserMetier.builder()
                .id(userId)
                .email("test@example.com")
                .password("hashedPassword")
                .firstName("Jean")
                .lastName("Dupont")
                .enabled(true)
                .roles(Set.of(role))
                .created(now)
                .build();
    }

    @Nested
    @DisplayName("Méthodes de requêtage (Queries)")
    class QueryTests {

        @Test
        @DisplayName("findByEmail - Should return UserMetier when entity exists")
        void findByEmail_ShouldReturnUser_WhenEntityExists() {
            // Given
            String email = "test@example.com";
            when(userRepository.findByEmail(email)).thenReturn(Optional.of(userEntity));
            when(mapper.toDomain(userEntity)).thenReturn(userDomain);

            // When
            Optional<UserMetier> result = userAdapter.findByEmail(email);

            // Then
            assertThat(result).isPresent().contains(userDomain);
            verify(userRepository, times(1)).findByEmail(email);
            verify(mapper, times(1)).toDomain(userEntity);
        }

        @Test
        @DisplayName("findByEmail - Should return empty Optional when entity does not exist")
        void findByEmail_ShouldReturnEmpty_WhenEntityNotFound() {
            // Given
            String email = "unknown@example.com";
            when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

            // When
            Optional<UserMetier> result = userAdapter.findByEmail(email);

            // Then
            assertThat(result).isEmpty();
            verify(userRepository, times(1)).findByEmail(email);
            verifyNoInteractions(mapper);
        }

        @Test
        @DisplayName("findById - Should return UserMetier when entity exists")
        void findById_ShouldReturnUser_WhenEntityExists() {
            // Given
            when(userRepository.findById(userId)).thenReturn(Optional.of(userEntity));
            when(mapper.toDomain(userEntity)).thenReturn(userDomain);

            // When
            Optional<UserMetier> result = userAdapter.findById(userId);

            // Then
            assertThat(result).isPresent().contains(userDomain);
            verify(userRepository, times(1)).findById(userId);
            verify(mapper, times(1)).toDomain(userEntity);
        }

        @Test
        @DisplayName("findById - Should return empty Optional when entity does not exist")
        void findById_ShouldReturnEmpty_WhenEntityNotFound() {
            // Given
            UUID unknownId = UUID.randomUUID();
            when(userRepository.findById(unknownId)).thenReturn(Optional.empty());

            // When
            Optional<UserMetier> result = userAdapter.findById(unknownId);

            // Then
            assertThat(result).isEmpty();
            verify(userRepository, times(1)).findById(unknownId);
            verifyNoInteractions(mapper);
        }

        @Test
        @DisplayName("existsByEmail - Should return true when user exists")
        void existsByEmail_ShouldReturnTrue_WhenEmailExists() {
            // Given
            String email = "test@example.com";
            when(userRepository.existsByEmail(email)).thenReturn(true);

            // When
            Boolean exists = userAdapter.existsByEmail(email);

            // Then
            assertThat(exists).isTrue();
            verify(userRepository, times(1)).existsByEmail(email);
            verifyNoInteractions(mapper);
        }

        @Test
        @DisplayName("existsByEmail - Should return false when user does not exist")
        void existsByEmail_ShouldReturnFalse_WhenEmailDoesNotExist() {
            // Given
            String email = "unknown@example.com";
            when(userRepository.existsByEmail(email)).thenReturn(false);

            // When
            Boolean exists = userAdapter.existsByEmail(email);

            // Then
            assertThat(exists).isFalse();
            verify(userRepository, times(1)).existsByEmail(email);
            verifyNoInteractions(mapper);
        }
    }

    @Nested
    @DisplayName("Méthodes de persistance (Commands)")
    class CommandTests {

        @Test
        @DisplayName("save - Should map UserMetier to UserEntity and save via repository")
        void save_ShouldMapAndSaveEntity() {
            // Given
            ArgumentCaptor<UserEntity> entityCaptor = ArgumentCaptor.forClass(UserEntity.class);
            when(mapper.toEntity(userDomain)).thenReturn(userEntity);

            // When
            userAdapter.save(userDomain);

            // Then
            verify(mapper, times(1)).toEntity(userDomain);
            verify(userRepository, times(1)).save(entityCaptor.capture());

            UserEntity savedEntity = entityCaptor.getValue();
            assertThat(savedEntity).isEqualTo(userEntity);
            assertThat(savedEntity.getId()).isEqualTo(userId);
            assertThat(savedEntity.getEmail()).isEqualTo("test@example.com");
        }

        @Test
        @DisplayName("delete - Should map UserMetier to UserEntity and delete by id")
        void delete_ShouldMapAndDeleteById() {
            // Given
            when(mapper.toEntity(userDomain)).thenReturn(userEntity);

            // When
            userAdapter.delete(userDomain);

            // Then
            verify(mapper, times(1)).toEntity(userDomain);
            verify(userRepository, times(1)).deleteById(userId);
        }
    }
}