package fr.nowone.francegeoapi.api.controller;

import fr.nowone.francegeoapi.api.dto.ImmutableImportMessage;
import fr.nowone.francegeoapi.api.dto.ImportMessage;
import fr.nowone.francegeoapi.domain.ports.primary.GeoPrimaryPort;
import fr.nowone.francegeoapi.domain.ports.primary.UserPrimaryPort;
import fr.nowone.francegeoapi.infrastructure.config.RabbitMQConfig;
import fr.nowone.francegeoapi.security.JwtAuthFilter;
import fr.nowone.francegeoapi.security.JwtUtils;
import fr.nowone.francegeoapi.security.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class})
class AdminControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @MockitoBean
    private GeoPrimaryPort geoPrimaryPort;

    @MockitoBean
    private UserPrimaryPort userPrimaryPort;

    @Nested
    @DisplayName("GET /launch-import")
    class LaunchImportTests {

        @Test
        @DisplayName("Should send a message RabbitMQ and send back a success message")
        @WithMockUser(roles = "ADMIN")
        void shouldLaunchImportSuccessfully() throws Exception {
            String typeParam = "COMMUNE";
            ImportMessage expectedMessage = ImmutableImportMessage.builder()
                    .type(typeParam)
                    .build();

            mockMvc.perform(get("/api/admin/launch-import")
                            .param("type", typeParam)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().string("Ordre d'importation envoyé pour : " + typeParam));

            verify(rabbitTemplate).convertAndSend(
                    RabbitMQConfig.IMPORT_EXCHANGE,
                    RabbitMQConfig.IMPORT_ROUTING_KEY,
                    expectedMessage
            );
        }
    }

    @Nested
    @DisplayName("Get /compute-population")
    class ComputePopulationTests {

        @Test
        @DisplayName("Should call service to calcule population")
        @WithMockUser(roles = "ADMIN")
        void shouldComputePopulationSuccessfully() throws Exception {
            doNothing().when(geoPrimaryPort).updateAllPopulation();

            mockMvc.perform(get("/api/admin/compute-population")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().string("Calcul des populations terminé !"));

            verify(geoPrimaryPort).updateAllPopulation();
        }
    }

    @Nested
    @DisplayName("GET /compute/position")
    class ComputePositionTests {

        @Test
        @DisplayName("Should send a RabbitMQ message of type CENTRE and return 200 OK")
        @WithMockUser(roles = "ADMIN")
        void shouldLaunchComputeCentreSuccessfully() throws Exception {
            ImportMessage expectedMessage = ImmutableImportMessage.builder()
                    .type("CENTRE")
                    .build();

            mockMvc.perform(get("/api/admin/compute/position")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().string("Récupération de la position des communes"));

            verify(rabbitTemplate).convertAndSend(
                    RabbitMQConfig.IMPORT_EXCHANGE,
                    RabbitMQConfig.IMPORT_ROUTING_KEY,
                    expectedMessage
            );
        }
    }
}
