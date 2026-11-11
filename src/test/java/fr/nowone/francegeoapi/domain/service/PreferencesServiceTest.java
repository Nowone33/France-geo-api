package fr.nowone.francegeoapi.domain.service;

import fr.nowone.francegeoapi.domain.model.*;
import fr.nowone.francegeoapi.domain.ports.secondary.FavouriteCommuneSecondaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.UserSecondaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.WeatherAlertSecondaryPort;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PreferencesServiceTest {

    @Mock
    private UserSecondaryPort userport;

    @Mock
    private FavouriteCommuneSecondaryPort favouritePort;

    @Mock
    private WeatherAlertSecondaryPort weatherAlertPort;

    @InjectMocks
    private PreferencesService preferencesService;

    private UUID userId;
    private Role roleUser;
    private UserMetier existingUser;
    private FavouriteCommune favCommune;
    private List<FavouriteCommune> favouriteCommunes;
    private WeatherAlert weatherAlert;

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

        favCommune = ImmutableFavouriteCommune.builder()
                .id(UUID.randomUUID())
                .userMetier(existingUser)
                .communeCode("17000")
                .addedAt(LocalDateTime.now())
                .build();

        FavouriteCommune favCommune2 = ImmutableFavouriteCommune.builder()
                .id(UUID.randomUUID())
                .userMetier(existingUser)
                .communeCode("44000")
                .addedAt(LocalDateTime.now())
                .build();

        favouriteCommunes = List.of(favCommune, favCommune2);

        weatherAlert = ImmutableWeatherAlert.builder()
                .id(UUID.randomUUID())
                .typeAlert(TypeAlert.TEMPERATURE_MAX)
                .thresholdValue(45)
                .user(existingUser)
                .communeCode(favCommune.getCommuneCode())
                .isActive(true)
                .lastTriggeredAt(LocalDateTime.now().minusHours(2))
                .build();
    }


    @Nested
    @DisplayName("addFavriteCommune")
    class AddFavriteCommune {

        @Test
        @DisplayName("addFavourite - Should add new favorite Commune to a user")
        void shouldAddFavriteCommune() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(favouritePort.existByUserAndCommune(existingUser.getId(), "17000")).thenReturn(false);

            preferencesService.addFavourite(existingUser.getEmail(), "17000");

            ArgumentCaptor<FavouriteCommune> favCaptor =  ArgumentCaptor.forClass(FavouriteCommune.class);
            verify(favouritePort).save(favCaptor.capture());

            FavouriteCommune savedFav = favCaptor.getValue();

            assertThat(savedFav.getUserMetier().getId()).isEqualTo(existingUser.getId());
            assertThat(savedFav.getUserMetier().getEmail()).isEqualTo(existingUser.getEmail());
            assertThat(savedFav.getUserMetier().getFirstName()).isEqualTo(existingUser.getFirstName());
            assertThat(savedFav.getUserMetier().getLastName()).isEqualTo(existingUser.getLastName());
            assertThat(savedFav.getCommuneCode()).isEqualTo(favCommune.getCommuneCode());
            assertThat(savedFav.getAddedAt()).isNotNull();

        }

        @Test
        @DisplayName("addFavourite - Should failed if user does not exist")
        void shouldAddFavriteCommune_failedIfUserDoesNotExist() {
            when(userport.findByEmail("kim_dokja@test.com")).thenReturn(Optional.empty());


            assertThatThrownBy(() -> preferencesService.addFavourite("kim_dokja@test.com", "17000"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");


            verifyNoInteractions(favouritePort);
            verify(favouritePort, never()).save(any());
        }

        @Test
        @DisplayName("addFavourite - Should failed if commune already in fav")
        void shouldAddFavriteCommune_failedIfCommuneAlreadyInFav() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(favouritePort.existByUserAndCommune(existingUser.getId(), "17000")).thenReturn(true);


            assertThatThrownBy(() -> preferencesService.addFavourite("jean.dupont@test.com", "17000"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Cette commune est déjà dans vos favoris.");


            verify(favouritePort, never()).save(any());
        }



    }

    @Nested
    @DisplayName("findFavriteCommunes")
    class FindFavriteCommunes {

        @Test
        @DisplayName("getFavouriteCommunes - should return list of favourite communes")
        void shouldReturnFavouriteCommunes() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(favouritePort.findAllByUser_Id(existingUser.getId())).thenReturn(favouriteCommunes);

            List<FavouriteCommune> favResult = preferencesService.getFavouriteCommunes("jean.dupont@test.com");

            assertThat(favResult).isEqualTo(favouriteCommunes);
        }

        @Test
        @DisplayName("getFavouriteCommunes - should throw exception if user is unknown")
        void shouldReturnFavouriteCommunes_failedIfUserDoesNotExist() {
            when(userport.findByEmail("sun_jing_woo@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.getFavouriteCommunes("sun_jing_woo@test.com"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verifyNoInteractions(favouritePort);
        }

    }

    @Nested
    @DisplayName("removeFavourite")
    class RemoveFavouriteCommune {

        @Test
        @DisplayName("removeFavourite - Should delete favourite commune for user")
        void shouldRemoveFavouriteCommune() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));

            preferencesService.removeFavourite("jean.dupont@test.com", "17000");

            verify(favouritePort).deleteByUserAndCommuneCode(existingUser.getId(), "17000");
            verifyNoInteractions(weatherAlertPort);
        }

        @Test
        @DisplayName("removeFavourite - Should throw exception if user does not exist")
        void shouldRemoveFavouriteCommune_failedIfUserDoesNotExist() {
            when(userport.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.removeFavourite("unknown@test.com", "17000"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verifyNoInteractions(favouritePort);
        }
    }

    @Nested
    @DisplayName("addAlert")
    class AddAlert {

        @Test
        @DisplayName("addAlert - Should create active weather alert and save it")
        void shouldAddAlert() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));

            preferencesService.addAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX, 35.0);

            ArgumentCaptor<WeatherAlert> alertCaptor = ArgumentCaptor.forClass(WeatherAlert.class);
            verify(weatherAlertPort).save(alertCaptor.capture());

            WeatherAlert savedAlert = alertCaptor.getValue();
            assertThat(savedAlert.getUser()).isEqualTo(existingUser);
            assertThat(savedAlert.getCommuneCode()).isEqualTo("17000");
            assertThat(savedAlert.getTypeAlert()).isEqualTo(TypeAlert.TEMPERATURE_MAX);
            assertThat(savedAlert.getThresholdValue()).isEqualTo(35.0);
            assertThat(savedAlert.isActive()).isTrue();
            assertThat(savedAlert.getLastTriggeredAt()).isNull();
        }

        @Test
        @DisplayName("addAlert - Should throw exception if user does not exist")
        void shouldAddAlert_failedIfUserDoesNotExist() {
            when(userport.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.addAlert("unknown@test.com", "17000", TypeAlert.TEMPERATURE_MAX, 35.0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verifyNoInteractions(weatherAlertPort);
        }
    }

    @Nested
    @DisplayName("updateAlert")
    class UpdateAlert {

        @Test
        @DisplayName("updateAlert - Should update threshold while preserving id and lastTriggeredAt")
        void shouldUpdateAlert() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(weatherAlertPort.findByUserIdAndCommuneCodeAndTypeAlert(userId, "17000", TypeAlert.TEMPERATURE_MAX))
                    .thenReturn(Optional.of(weatherAlert));

            preferencesService.updateAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX, 50.0);

            ArgumentCaptor<WeatherAlert> alertCaptor = ArgumentCaptor.forClass(WeatherAlert.class);
            verify(weatherAlertPort).save(alertCaptor.capture());

            WeatherAlert updatedAlert = alertCaptor.getValue();
            assertThat(updatedAlert.getId()).isEqualTo(weatherAlert.getId());
            assertThat(updatedAlert.getUser()).isEqualTo(existingUser);
            assertThat(updatedAlert.getCommuneCode()).isEqualTo("17000");
            assertThat(updatedAlert.getTypeAlert()).isEqualTo(TypeAlert.TEMPERATURE_MAX);
            assertThat(updatedAlert.getThresholdValue()).isEqualTo(50.0);
            assertThat(updatedAlert.getLastTriggeredAt()).isEqualTo(weatherAlert.getLastTriggeredAt());
        }

        @Test
        @DisplayName("updateAlert - Should throw exception if alert does not exist")
        void shouldUpdateAlert_failedIfAlertDoesNotExist() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(weatherAlertPort.findByUserIdAndCommuneCodeAndTypeAlert(userId, "17000", TypeAlert.TEMPERATURE_MAX))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.updateAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX, 50.0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Aucune alerte ne correspond à la recherche");

            verify(weatherAlertPort, never()).save(any());
        }

        @Test
        @DisplayName("updateAlert - Should throw exception if user does not exist")
        void shouldUpdateAlert_failedIfUserDoesNotExist() {
            when(userport.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.updateAlert("unknown@test.com", "17000", TypeAlert.TEMPERATURE_MAX, 50.0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verifyNoInteractions(weatherAlertPort);
        }
    }

    @Nested
    @DisplayName("silentAlert")
    class SilentAlert {

        @Test
        @DisplayName("silentAlert - Should set isActive to false while preserving alert fields")
        void shouldSilentAlert() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(weatherAlertPort.findByUserIdAndCommuneCodeAndTypeAlert(userId, "17000", TypeAlert.TEMPERATURE_MAX))
                    .thenReturn(Optional.of(weatherAlert));

            preferencesService.silentAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX);

            ArgumentCaptor<WeatherAlert> alertCaptor = ArgumentCaptor.forClass(WeatherAlert.class);
            verify(weatherAlertPort).save(alertCaptor.capture());

            WeatherAlert silencedAlert = alertCaptor.getValue();
            assertThat(silencedAlert.isActive()).isFalse();
            assertThat(silencedAlert.getId()).isEqualTo(weatherAlert.getId());
            assertThat(silencedAlert.getUser()).isEqualTo(weatherAlert.getUser());
            assertThat(silencedAlert.getCommuneCode()).isEqualTo(weatherAlert.getCommuneCode());
            assertThat(silencedAlert.getTypeAlert()).isEqualTo(weatherAlert.getTypeAlert());
            assertThat(silencedAlert.getThresholdValue()).isEqualTo(weatherAlert.getThresholdValue());
            assertThat(silencedAlert.getLastTriggeredAt()).isEqualTo(weatherAlert.getLastTriggeredAt());
        }

        @Test
        @DisplayName("silentAlert - Should throw exception if alert does not exist")
        void shouldSilentAlert_failedIfAlertDoesNotExist() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(weatherAlertPort.findByUserIdAndCommuneCodeAndTypeAlert(userId, "17000", TypeAlert.TEMPERATURE_MAX))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.silentAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Aucune alerte ne correspond à la recherche");

            verify(weatherAlertPort, never()).save(any());
        }

        @Test
        @DisplayName("silentAlert - Should throw exception if user does not exist")
        void shouldSilentAlert_failedIfUserDoesNotExist() {
            when(userport.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.silentAlert("unknown@test.com", "17000", TypeAlert.TEMPERATURE_MAX))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verifyNoInteractions(weatherAlertPort);
        }
    }

    @Nested
    @DisplayName("removeAlert")
    class RemoveAlert {

        @Test
        @DisplayName("removeAlert - Should delete existing alert")
        void shouldRemoveAlert() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(weatherAlertPort.findByUserIdAndCommuneCodeAndTypeAlert(userId, "17000", TypeAlert.TEMPERATURE_MAX))
                    .thenReturn(Optional.of(weatherAlert));

            preferencesService.removeAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX);

            verify(weatherAlertPort).delete(weatherAlert);
        }

        @Test
        @DisplayName("removeAlert - Should throw exception if alert does not exist")
        void shouldRemoveAlert_failedIfAlertDoesNotExist() {
            when(userport.findByEmail("jean.dupont@test.com")).thenReturn(Optional.of(existingUser));
            when(weatherAlertPort.findByUserIdAndCommuneCodeAndTypeAlert(userId, "17000", TypeAlert.TEMPERATURE_MAX))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.removeAlert("jean.dupont@test.com", "17000", TypeAlert.TEMPERATURE_MAX))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Aucune alerte ne correspond à la recherche");

            verify(weatherAlertPort, never()).delete(any());
        }

        @Test
        @DisplayName("removeAlert - Should throw exception if user does not exist")
        void shouldRemoveAlert_failedIfUserDoesNotExist() {
            when(userport.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> preferencesService.removeAlert("unknown@test.com", "17000", TypeAlert.TEMPERATURE_MAX))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Utilisateur introuvable");

            verifyNoInteractions(weatherAlertPort);
        }
    }


}