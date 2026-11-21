package fr.nowone.francegeoapi.domain.service;

import fr.nowone.francegeoapi.domain.model.*;
import fr.nowone.francegeoapi.domain.ports.primary.PreferencesPrimaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.FavouriteCommuneSecondaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.UserSecondaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.WeatherAlertSecondaryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/*
       Dans ce service on va gérer tout ce qui à trait à la gestion des favoris et des alertes

       - ajout d'une commune aux favoris d'un utilisateur
       - recuperation des communes favorites d'un utilisateur
       - suppression d'une commune des favorites d'un utilisateur

       - association d'une alerte sur une des communes favorites de l'utilisateur
       - modification de l'alerte
       - desactivation de l'alerte (peut être entendu comme une modification)
       - suppression de l'alerte

    */
@Service
public class PreferencesService implements PreferencesPrimaryPort {

    private final UserSecondaryPort userPort;
    private final FavouriteCommuneSecondaryPort favouritePort;
    private final WeatherAlertSecondaryPort alertSecondaryPort;


    public PreferencesService(UserSecondaryPort userPort, FavouriteCommuneSecondaryPort favouritePort, WeatherAlertSecondaryPort alertSecondaryPort) {
        this.userPort = userPort;
        this.favouritePort = favouritePort;
        this.alertSecondaryPort = alertSecondaryPort;
    }

    @Override
    @Transactional
    public void addFavourite(String userMail, String communeCode) {
        UserMetier user = userPort.findByEmail(userMail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        List<FavouriteCommune> favorites = favouritePort.findAllByUser_Id(user.getId());
        boolean exists = favorites.stream()
                .anyMatch(fav -> fav.getCommuneCode().equals(communeCode));

        if(exists){
            throw new IllegalStateException("Cette commune est déjà dans vos favoris.");
        }
        FavouriteCommune favourite = ImmutableFavouriteCommune.builder()
                .userMetier(user)
                .communeCode(communeCode)
                .addedAt(LocalDateTime.now())
                .build();

        favouritePort.save(favourite);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FavouriteCommune> getFavouriteCommunes(String userMail) {
        UserMetier user = userPort.findByEmail(userMail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        return favouritePort.findAllByUser_Id(user.getId());
    }

    @Override
    @Transactional
    public void removeFavourite(String userMail, String communeCode) {
        UserMetier user = userPort.findByEmail(userMail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));
        favouritePort.deleteByUserAndCommuneCode(user.getId(), communeCode);

    }

    @Override
    @Transactional
    public void addAlert(String userMail, String communeCode, TypeAlert type, double threshold) {
        UserMetier user = userPort.findByEmail(userMail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        WeatherAlert alert = ImmutableWeatherAlert.builder()
                .user(user)
                .communeCode(communeCode)
                .typeAlert(type)
                .tresholdValue(threshold)
                .build();

        alertSecondaryPort.save(alert);
    }

    @Override
    @Transactional
    public void updateAlert(String userMail, String communeCode, TypeAlert type, double threshold) {
        UserMetier user = userPort.findByEmail(userMail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        // Recuperer l'alerte qui fait l'objet de la mise à jour
        WeatherAlert alert =  alertSecondaryPort.findByUserIdAndCommuneCodeAndTypeAlert(user.getId(), communeCode, type).orElse(null);

        if(alert == null){
            throw new IllegalArgumentException("Aucune alerte ne correspond à la recherche");
        }
        // Préparer la mise à jour de l'alerte
        WeatherAlert toBeUpdated = ImmutableWeatherAlert.builder()
                .id(alert.getId())
                .user(user)
                .communeCode(communeCode)
                .typeAlert(type)
                .tresholdValue(threshold)
                .lastTriggerAt(alert.getLastTriggerAt())
                .build();

        alertSecondaryPort.save(toBeUpdated);
    }

    @Override
    @Transactional
    public void silentAlert(String userEmail, String communeCode, TypeAlert type) {
        UserMetier user = userPort.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        WeatherAlert alert =
                alertSecondaryPort.findByUserIdAndCommuneCodeAndTypeAlert(user.getId(), communeCode, type).orElse(null);

        if(alert == null){
           throw new IllegalArgumentException("Aucune alerte ne correspond à la recherche");
        }
        WeatherAlert inactiveAlert = ImmutableWeatherAlert.builder()
                .id(alert.getId())
                .user(alert.getUser())
                .communeCode(alert.getCommuneCode())
                .typeAlert(type)
                .tresholdValue(alert.getTresholdValue())
                .isActive(false)
                .lastTriggerAt(alert.getLastTriggerAt())
                .build();

        alertSecondaryPort.save(inactiveAlert);

    }

    @Override
    @Transactional
    public void removeAlert(String userMail, String communeCode, TypeAlert type) {
        UserMetier user = userPort.findByEmail(userMail)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        WeatherAlert alert =
                alertSecondaryPort
                        .findByUserIdAndCommuneCodeAndTypeAlert(user.getId(), communeCode, type)
                        .orElse(null);
        if(alert == null){
            throw new IllegalArgumentException("Aucune alerte ne correspond à la recherche");
        }
        alertSecondaryPort.delete(alert);
    }
}
