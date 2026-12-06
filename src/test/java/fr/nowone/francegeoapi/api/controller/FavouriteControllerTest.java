package fr.nowone.francegeoapi.api.controller;

import fr.nowone.francegeoapi.api.mapper.FavouriteCommuneDTOMapperImpl;
import fr.nowone.francegeoapi.domain.model.FavouriteCommune;
import fr.nowone.francegeoapi.domain.model.ImmutableFavouriteCommune;
import fr.nowone.francegeoapi.domain.model.ImmutableUserMetier;
import fr.nowone.francegeoapi.domain.model.UserMetier;
import fr.nowone.francegeoapi.domain.ports.primary.PreferencesPrimaryPort;
import fr.nowone.francegeoapi.security.JwtAuthFilter;
import fr.nowone.francegeoapi.security.JwtUtils;
import fr.nowone.francegeoapi.security.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FavouriteController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, FavouriteCommuneDTOMapperImpl.class})
class FavouriteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private PreferencesPrimaryPort preferencesPort;

    @Nested
    @DisplayName("POST - AddFavourite")
    class AddFavouriteTest {

        @Test
        @WithMockUser(username = "testUsername", roles = "USER")
        void test_addFavourite_success() throws Exception {
            mockMvc.perform(post("/api/favourites/{communeCode}", "17000"))
                    .andExpect(status().isOk());

            verify(preferencesPort, times(1))
                    .addFavourite("testUsername", "17000");
        }

        @Test
        void test_addFavourite_fail_notConnected() throws Exception {
            mockMvc.perform(post("/api/favourites/{communeCode}", "17000"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(preferencesPort);
        }
    }

    @Nested
    @DisplayName("GET - GetFavourites")
    class GetFavouritesTest {

        @Test
        @WithMockUser(username = "testUsername", roles = "USER")
        void test_getFavourites_success() throws Exception {
            UserMetier user = ImmutableUserMetier.builder()
                    .id(UUID.randomUUID())
                    .email("testUsername")
                    .password("hashedPassword")
                    .firstName("Jean")
                    .lastName("Dupont")
                    .enabled(true)
                    .roles(Set.of())
                    .created(LocalDateTime.now())
                    .build();

            FavouriteCommune fav1 = ImmutableFavouriteCommune.builder()
                    .id(UUID.randomUUID())
                    .userMetier(user)
                    .communeCode("17000")
                    .addedAt(LocalDateTime.now())
                    .build();

            FavouriteCommune fav2 = ImmutableFavouriteCommune.builder()
                    .id(UUID.randomUUID())
                    .userMetier(user)
                    .communeCode("86194")
                    .addedAt(LocalDateTime.now())
                    .build();

            when(preferencesPort.getFavouriteCommunes("testUsername"))
                    .thenReturn(List.of(fav1, fav2));

            mockMvc.perform(get("/api/favourites"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].communeCode").value("17000"))
                    .andExpect(jsonPath("$[1].communeCode").value("86194"));

            verify(preferencesPort, times(1))
                    .getFavouriteCommunes("testUsername");
        }

        @Test
        @WithMockUser(username = "testUsername", roles = "USER")
        void test_getFavourites_emptyList_success() throws Exception {
            when(preferencesPort.getFavouriteCommunes("testUsername"))
                    .thenReturn(List.of());

            mockMvc.perform(get("/api/favourites"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));

            verify(preferencesPort, times(1))
                    .getFavouriteCommunes("testUsername");
        }

        @Test
        void test_getFavourites_fail_notConnected() throws Exception {
            mockMvc.perform(get("/api/favourites"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(preferencesPort);
        }
    }

    @Nested
    @DisplayName("DELETE - DeleteFavourite")
    class DeleteFavouriteTest {

        @Test
        @WithMockUser(username = "testUsername", roles = "USER")
        void test_deleteFavourite_success() throws Exception {
            mockMvc.perform(delete("/api/favourites/{communeCode}", "17000"))
                    .andExpect(status().isNoContent());

            verify(preferencesPort, times(1))
                    .removeFavourite("testUsername", "17000");
        }

        @Test
        void test_deleteFavourite_fail_notConnected() throws Exception {
            mockMvc.perform(delete("/api/favourites/{communeCode}", "17000"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(preferencesPort);
        }
    }

}