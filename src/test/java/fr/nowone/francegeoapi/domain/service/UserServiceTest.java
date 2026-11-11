package fr.nowone.francegeoapi.domain.service;

import fr.nowone.francegeoapi.domain.model.ImmutableRole;
import fr.nowone.francegeoapi.domain.model.ImmutableUserMetier;
import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.domain.ports.secondary.RoleSecondaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.UserSecondaryPort;
import fr.nowone.francegeoapi.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserSecondaryPort userSecondaryPort;

    @Mock
    private RoleSecondaryPort roleSecondaryPort;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtils jwtUtils;

    @InjectMocks
    private UserService userService;

    private UUID userId;
    private Role roleUser;
    private UserMetier existingUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        roleUser = ImmutableRole.builder()
                .id(1L)
                .name("ROLE_USER")
                .build();

        existingUser = ImmutableUserMetier.builder()
                .id(userId)
                .email("jean.dupont@test.com")
                .password("$2a$10$hashedPassword")
                .firstName("Jean")
                .lastName("Dupont")
                .enabled(true)
                .roles(Set.of(roleUser))
                .created(LocalDateTime.now().minusDays(1))
                .build();
    }

    @Nested
    @DisplayName("register")
    class RegisterTests {

        @Test
        @DisplayName("Should encode password, assign ROLE_USER, enable account and save user")
        void register_ShouldSaveEncodedUserWithDefaultRole() {
            // Given
            when(userSecondaryPort.existsByEmail("jean.dupont@test.com")).thenReturn(false);
            when(passwordEncoder.encode("RawPass123")).thenReturn("$2a$10$encoded");
            when(roleSecondaryPort.findByName("ROLE_USER")).thenReturn(Optional.of(roleUser));

            // When
            userService.register("jean.dupont@test.com", "RawPass123", "Jean", "Dupont");

            // Then
            ArgumentCaptor<UserMetier> userCaptor = ArgumentCaptor.forClass(UserMetier.class);
            verify(userSecondaryPort).save(userCaptor.capture());

            UserMetier savedUser = userCaptor.getValue();
            assertThat(savedUser.getEmail()).isEqualTo("jean.dupont@test.com");
            assertThat(savedUser.getPassword()).isEqualTo("$2a$10$encoded");
            assertThat(savedUser.getFirstName()).isEqualTo("Jean");
            assertThat(savedUser.getLastName()).isEqualTo("Dupont");
            assertThat(savedUser.enabled()).isTrue();
            assertThat(savedUser.getRoles()).containsExactly(roleUser);
            assertThat(savedUser.getCreated()).isNotNull();
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException and never encode or save when email already exists")
        void register_ShouldThrow_WhenEmailAlreadyExists() {
            // Given
            when(userSecondaryPort.existsByEmail("jean.dupont@test.com")).thenReturn(true);

            // When / Then
            assertThatThrownBy(() -> userService.register("jean.dupont@test.com", "RawPass123", "Jean", "Dupont"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Il y a deja un compte associé à cet email");

            verifyNoInteractions(passwordEncoder, roleSecondaryPort);
            verify(userSecondaryPort, never()).save(any());
        }

        @Test
        @DisplayName("Should throw IllegalStateException when ROLE_USER is missing")
        void register_ShouldThrow_WhenDefaultRoleMissing() {
            // Given
            when(userSecondaryPort.existsByEmail("jean.dupont@test.com")).thenReturn(false);
            when(passwordEncoder.encode("RawPass123")).thenReturn("$2a$10$encoded");
            when(roleSecondaryPort.findByName("ROLE_USER")).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> userService.register("jean.dupont@test.com", "RawPass123", "Jean", "Dupont"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("ROLE_USER absent de la base de donnée");

            verify(userSecondaryPort, never()).save(any());
        }
    }

    @Nested
    @DisplayName("login")
    class LoginTests {

        @Test
        @DisplayName("Should return JWT token when user is enabled and password matches")
        void login_ShouldReturnJwtToken_WhenCredentialsAreValid() {
            // Given
            when(userSecondaryPort.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(passwordEncoder.matches("RawPass123", "$2a$10$hashedPassword")).thenReturn(true);
            when(jwtUtils.generateToken("jean.dupont@test.com")).thenReturn("jwt-token");

            // When
            String token = userService.login("jean.dupont@test.com", "RawPass123");

            // Then
            assertThat(token).isEqualTo("jwt-token");
        }

        @Test
        @DisplayName("Should throw BadCredentialsException when email is unknown")
        void login_ShouldThrow_WhenUserNotFound() {
            // Given
            when(userSecondaryPort.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> userService.login("unknown@test.com", "RawPass123"))
                    .isInstanceOf(BadCredentialsException.class);

            verifyNoInteractions(passwordEncoder, jwtUtils);
        }

        @Test
        @DisplayName("Should throw BadCredentialsException when account is disabled")
        void login_ShouldThrow_WhenAccountIsDisabled() {
            // Given
            UserMetier disabledUser = ImmutableUserMetier.copyOf(existingUser).withEnabled(false);
            when(userSecondaryPort.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(disabledUser));

            // When / Then
            assertThatThrownBy(() -> userService.login("jean.dupont@test.com", "RawPass123"))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessage("Ce compte est désactivé");

            verifyNoInteractions(passwordEncoder, jwtUtils);
        }

        @Test
        @DisplayName("Should throw BadCredentialsException when password does not match")
        void login_ShouldThrow_WhenPasswordIsWrong() {
            // Given
            when(userSecondaryPort.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(passwordEncoder.matches("WrongPass", "$2a$10$hashedPassword")).thenReturn(false);

            // When / Then
            assertThatThrownBy(() -> userService.login("jean.dupont@test.com", "WrongPass"))
                    .isInstanceOf(BadCredentialsException.class);

            verifyNoInteractions(jwtUtils);
        }
    }

    @Nested
    @DisplayName("deleteAccount")
    class DeleteAccountTests {

        @Test
        @DisplayName("Should delete user when email exists")
        void deleteAccount_ShouldDeleteUser_WhenFound() {
            // Given
            when(userSecondaryPort.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));

            // When
            userService.deleteAccount("jean.dupont@test.com");

            // Then
            verify(userSecondaryPort).delete(existingUser);
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when user does not exist")
        void deleteAccount_ShouldThrow_WhenUserNotFound() {
            // Given
            when(userSecondaryPort.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> userService.deleteAccount("unknown@test.com"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verify(userSecondaryPort, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("disableAccount")
    class DisableAccountTests {

        @Test
        @DisplayName("Should set enabled to false while preserving user fields and save")
        void disableAccount_ShouldDisableAndPreserveFields() {
            // Given
            when(userSecondaryPort.findById(userId)).thenReturn(Optional.of(existingUser));

            // When
            userService.disableAccount(userId);

            // Then
            ArgumentCaptor<UserMetier> userCaptor = ArgumentCaptor.forClass(UserMetier.class);
            verify(userSecondaryPort).save(userCaptor.capture());

            UserMetier savedUser = userCaptor.getValue();
            assertThat(savedUser.enabled()).isFalse();
            assertThat(savedUser.getId()).isEqualTo(existingUser.getId());
            assertThat(savedUser.getEmail()).isEqualTo(existingUser.getEmail());
            assertThat(savedUser.getPassword()).isEqualTo(existingUser.getPassword());
            assertThat(savedUser.getRoles()).isEqualTo(existingUser.getRoles());
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when user id does not exist")
        void disableAccount_ShouldThrow_WhenUserNotFound() {
            // Given
            UUID unknownId = UUID.randomUUID();
            when(userSecondaryPort.findById(unknownId)).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> userService.disableAccount(unknownId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verify(userSecondaryPort, never()).save(any());
        }
    }
}