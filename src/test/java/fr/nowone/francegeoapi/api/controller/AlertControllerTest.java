package fr.nowone.francegeoapi.api.controller;

import fr.nowone.francegeoapi.domain.model.TypeAlert;
import fr.nowone.francegeoapi.domain.ports.primary.PreferencesPrimaryPort;
import fr.nowone.francegeoapi.security.JwtAuthFilter;
import fr.nowone.francegeoapi.security.JwtUtils;
import fr.nowone.francegeoapi.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(AlertController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, })
class AlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private PreferencesPrimaryPort preferencesPort;

    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_addAlertSuccess() throws Exception {
        // BODY JSON -> alertRequest test mapping
        //String communeCode / typeAlert / double thresholdValue
        String alertJson = """
                {
                    "communeCode": "17000",
                    "typeAlert": "WIND_SPEED",
                    "thresholdValue": 25.5
                }
                """;

        // requête post avec le json
        mockMvc.perform(post("/api/alerts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(alertJson))
                .andExpect(status().isOk());  // vérifier que le retour de la requête est bien ok

        // vérifier qu'on transmet à preferences post l'userName, le codeCommune, l'enum typeAlert et la value seuil
        verify(preferencesPort, times(1))
                .addAlert("testUsername", "17000", TypeAlert.WIND_SPEED, 25.5);
    }


    @Test
    @WithMockUser(username = "testUsername" , roles = "USER")
    void test_addAlertFailure() throws Exception {
        // vérifier si JSON malformé que la requête renvoie badrequest

        String alertJson = """
                {
                    "typeAlert": "WIND_SPEED",
                    "thresholdValue": 25.5
                }
                """;

        mockMvc.perform(post("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alertJson))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(preferencesPort);
    }


    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_updateAlertSuccess() throws Exception {
        // BODY JSON -> alertRequest test mapping
        //String communeCode / typeAlert / double thresholdValue
        String alertJson = """
                {
                    "communeCode": "17000",
                    "typeAlert": "SNOW",
                    "thresholdValue": 10
                }
                """;

        mockMvc.perform(put("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alertJson))
                .andExpect(status().isOk()); // doit renvoyer ok


        verify(preferencesPort, times(1))
                .updateAlert("testUsername", "17000", TypeAlert.SNOW, 10);
    }

    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_updateAlertFailure() throws Exception {

        // si le json malformé doit renvoyer badrequest
        String alertJson = """
                {
                    "typeAlert": "SNOW",
                    "thresholdValue": 25.5
                }
                """;

        mockMvc.perform(put("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alertJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(preferencesPort);
    }


    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_silentAlert_success() throws Exception {

        mockMvc.perform(patch("/api/alerts/{communeCode}/{typeAlert}/silent", "86000", "SNOW" ))
                .andExpect(status().isOk());

        verify(preferencesPort, times(1))
                .silentAlert("testUsername", "86000", TypeAlert.SNOW);
    }

    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_silentAlert_failure() throws Exception {
        mockMvc.perform(patch("/api/alerts//{communeCode}/{typeAlert}/silent","27000", null))
                .andExpect(status().isBadRequest());

       verifyNoInteractions(preferencesPort);
    }

    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_removeAlertSuccess() throws Exception {
        mockMvc.perform(delete("/api/alerts/{communeCode}/{typeAlert}", "86000", "SNOW" ))
                .andExpect(status().isNoContent());

        verify(preferencesPort, times(1))
                .removeAlert("testUsername", "86000", TypeAlert.SNOW);

    }

    @Test
    @WithMockUser(username = "testUsername", roles = "USER")
    void test_removeAlertFailure() throws Exception {
        mockMvc.perform(delete("/api/alerts/{communeCode}/{typeAlert}", "86000", "INVALIDE TYPE" ))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(preferencesPort);

    }
}