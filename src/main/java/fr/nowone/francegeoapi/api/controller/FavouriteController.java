package fr.nowone.francegeoapi.api.controller;

import fr.nowone.francegeoapi.api.dto.FavouriteCommuneDTO;
import fr.nowone.francegeoapi.api.mapper.FavouriteCommuneDTOMapper;
import fr.nowone.francegeoapi.domain.model.FavouriteCommune;
import fr.nowone.francegeoapi.domain.ports.primary.PreferencesPrimaryPort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favourites")
public class FavouriteController {

    private final PreferencesPrimaryPort preferencesPort;
    private final FavouriteCommuneDTOMapper mapper;

    public FavouriteController(PreferencesPrimaryPort preferencesPort, FavouriteCommuneDTOMapper mapper) {
        this.preferencesPort = preferencesPort;
        this.mapper = mapper;
    }

    @PostMapping("/{communeCode}")
    public ResponseEntity<Void> addFavourite(
            @PathVariable("communeCode") String codeCommune,
            @AuthenticationPrincipal UserDetails user){

        preferencesPort.addFavourite(user.getUsername(), codeCommune);
        return ResponseEntity.ok().build();
    }

    @GetMapping()
    public ResponseEntity<List<FavouriteCommuneDTO>> getFavourites(@AuthenticationPrincipal UserDetails user){
        List<FavouriteCommune> favFromDomain = preferencesPort.getFavouriteCommunes(user.getUsername());
        return ResponseEntity.ok(favFromDomain.stream().map(mapper::toDto).toList());

    }

    @DeleteMapping("/{communeCode}")
    public ResponseEntity<Void> deleteFavourite(
            @PathVariable("communeCode") String codeCommune,
            @AuthenticationPrincipal UserDetails user){

        preferencesPort.removeFavourite(user.getUsername(), codeCommune);
        return ResponseEntity.noContent().build(); //204
    }
}
