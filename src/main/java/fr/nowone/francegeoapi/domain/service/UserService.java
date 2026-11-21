package fr.nowone.francegeoapi.domain.service;

import fr.nowone.francegeoapi.domain.model.ImmutableUserMetier;
import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.domain.ports.primary.UserPrimaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.RoleSecondaryPort;
import fr.nowone.francegeoapi.domain.ports.secondary.UserSecondaryPort;
import fr.nowone.francegeoapi.security.JwtUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
  /*
    Je suppose que je vais avoir besoin d'un service qui va gérer

    - [Inscription] tout ce qui hachage des mots de passe lors des inscriptions d'un nouvel utilisateur
    - [Connexion] accorder la connexion apres vérification du mot de passe
    - [Suppression] gérer la demande de suppression d'un utilisateur
    - [Desactivation] gérer la desactivation d'un utilisateur par un admin
    - [Favoris - Alerte] gérer la récupération d'un utilisateur par son token
    - [Favoris - Alerte] gérer la récupération d'un utilisateur par son mot de passe

     */

@Service
public class UserService implements UserPrimaryPort {


    private final UserSecondaryPort userSecondaryPort;
    private final RoleSecondaryPort  roleSecondaryPort;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public UserService(UserSecondaryPort userSecondaryPort, RoleSecondaryPort roleSecondaryPort, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
        this.userSecondaryPort = userSecondaryPort;
        this.roleSecondaryPort = roleSecondaryPort;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    @Override
    @Transactional
    public void register(String email, String rawPassword, String firstName, String lastName) {
        if(userSecondaryPort.existsByEmail(email)){
            throw new IllegalArgumentException("Il y a deja un compte associé à cet email");
        }
        String hashedPassword = passwordEncoder.encode(rawPassword);
        // A virer (les roles sont inscrits avec un script en BDD) un nouvel utilisateur sera set par défaut avec le role user.
        // L'admin via son dashboard pourra ensuite faire une elevation de privilège.
        Role defaultRole = roleSecondaryPort.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("ROLE_USER absent de la base de donnée"));
        // 4. Crée et sauvegarde l'entité
        UserMetier newUser = ImmutableUserMetier.builder()
                .email(email)
                .password(hashedPassword)
                .firstName(firstName)
                .lastName(lastName)
                .roles(Set.of(defaultRole))
                .build();
        userSecondaryPort.save(newUser);
    }

    @Override
    public String login(String email, String rawPassword) {
        UserMetier user =  userSecondaryPort.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Informations de connexion invalides"));
        // Le compte est actif ?
        if(!user.enabled()){
            throw new BadCredentialsException("Ce compte est désactivé");
        }

        // Le mot de passe est correct ?
        if(!passwordEncoder.matches(rawPassword, user.getPassword())){
            throw new BadCredentialsException("Credenciales incorrectas");
        }

        return jwtUtils.generateToken(email);
    }

    @Override
    @Transactional
    public void deleteAccount(String email) {
        UserMetier user = userSecondaryPort.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        userSecondaryPort.delete(user);
    }

    @Override
    @Transactional
    public void disableAccount(UUID userId) {
        UserMetier user = userSecondaryPort.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));

        UserMetier toBeDisabled = ImmutableUserMetier.builder()
                .id(user.getId())
                .email(user.getEmail())
                .password(user.getPassword())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .enabled(false)
                .roles(user.getRoles())
                .created(user.getCreated())
                .updated(user.getUpdated())
                .favouriteCommunes(user.getFavouriteCommunes())
                .weatherAlerts(user.getWeatherAlerts())
                .build();
        userSecondaryPort.save(toBeDisabled);
    }

}
