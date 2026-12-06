package fr.nowone.francegeoapi.api.controller;

import fr.nowone.francegeoapi.domain.ports.primary.UserPrimaryPort;
import fr.nowone.francegeoapi.security.JwtAuthFilter;
import fr.nowone.francegeoapi.security.JwtUtils;
import fr.nowone.francegeoapi.security.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private UserPrimaryPort userPrimaryPort;

    @Nested
    @DisplayName("POST - SignUp")
    class SignUpTest {

        @Test
        void test_signUp_success() throws Exception {
            String userJson = """
                    {
                        "email" : "testuseremail@test.com",
                        "password" : "T3stpassword",
                        "firstName" : "testfirstname",
                        "lastName" : "testlastname"
                    }
                    """;

            mockMvc.perform(post("/api/auth/signUp")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(userJson))
                    .andExpect(status().isCreated());

            verify(userPrimaryPort, times(1))
                    .register("testuseremail@test.com", "T3stpassword", "testfirstname", "testlastname");
        }

        @Test
        void test_signUp_fail() throws Exception {
            String userJson = """
                    {
                        "email" : "testuseremail@test.com",
                        "password" : "",
                        "firstName" : "testfirstname",
                        "lastName" : "testlastname"
                    }
                    """;

            mockMvc.perform(post("/api/auth/signUp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(userJson))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(userPrimaryPort);
        }
    }

    @Nested
    @DisplayName("POST - SignIn")
    class SignInTest {

        @Test
        void test_signIn_success() throws Exception {
            String loginJson = """
                    {
                        "email" : "testuseremail@test.com",
                        "password" : "T3stpassword"
                    }
                    """;

            mockMvc.perform(post("/api/auth/signIn")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk());

            verify(userPrimaryPort, times(1))
                    .login("testuseremail@test.com", "T3stpassword");

        }

        @Test
        void test_signIn_fail_emptyPassword() throws Exception {
            String loginJson = """
                    {
                        "email" : "testuseremail@test.com",
                        "password" : ""
                    }
                    """;

            mockMvc.perform(post("/api/auth/signIn")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(userPrimaryPort);
        }

        @Test
        void test_signIn_fail_wrongCredentials() throws Exception {
            String loginJson = """
                    {
                        "email" : "testuseremail@test.com",
                        "password" : "test"
                    }
                    """;

            when(userPrimaryPort.login("testuseremail@test.com", "test")).thenThrow(BadCredentialsException.class);

            mockMvc.perform(post("/api/auth/signIn")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isUnauthorized());

        }

    }

    @Nested
    @DisplayName("POST - SignOut")
    class SignOutTest {

        @Test
        @WithMockUser(username = "test@user.com", roles = "USER")
        void test_signOut_success() throws Exception {

            mockMvc.perform(post("/api/auth/signOut"))
                    .andExpect(status().isOk());
        }

        @Test
        void test_signOut_fail() throws Exception {
            mockMvc.perform(post("/api/auth/signOut"))
                    .andExpect(status().isForbidden());

        }

    }

    @Nested
    @DisplayName("DELETE - Unsuscribe")
    class UnsuscribeTest {
        @Test
        @WithMockUser(username = "testUserName@email.com", roles = "USER")
        void test_unsuscribe_success() throws Exception {

            mockMvc.perform(delete("/api/auth/delete"))
                    .andExpect(status().isOk());

        }

        @Test
        @WithMockUser(username = "testNoUser@email.com", roles = "USER")
        void test_unsuscribe_fail_emailNotFound() throws Exception {


            doThrow( new IllegalArgumentException("Utilisateur introuvable"))
                    .when(userPrimaryPort).deleteAccount("testNoUser@email.com");

            mockMvc.perform(delete("/api/auth/delete"))
                    .andExpect(status().isBadRequest());

        }
        @Test
        void test_unsuscribe_fail_notConnected() throws Exception {

            mockMvc.perform(delete("/api/auth/delete"))
                    .andExpect(status().isForbidden());

        }


    }

}