package com.clubdeportivo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.clubdeportivo.dtos.auth.AuthResponseDTO;
import com.clubdeportivo.dtos.auth.LoginRequest;
import com.clubdeportivo.dtos.auth.RefreshRequest;
import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.services.auth.IAuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController - Tests Unitarios")
class AuthControllerTest {

    @Mock
    private IAuthService authService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private LocalValidatorFactoryBean validator;

    private static final String TOKEN = "jwt-token-mock";
    private static final String REFRESH_TOKEN = "refresh-token-mock";
    private static final String NOMBRE = "John";
    private static final String EMAIL = "john.doe@test.com";
    private static final List<String> ROLES = List.of("ROLE_USER");

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .setValidator(validator)
                .build();
    }

    // ============================================================
    // Helpers
    // ============================================================

    private AuthResponseDTO buildAuthResponse() {
        return new AuthResponseDTO(
                TOKEN,
                REFRESH_TOKEN,
                "Bearer",
                3600L,
                NOMBRE,
                EMAIL,
                ROLES
        );
    }

    private LoginRequest buildLoginRequest() {
        return new LoginRequest(EMAIL, "password123");
    }

    private RefreshRequest buildRefreshRequest() {
        return new RefreshRequest(REFRESH_TOKEN);
    }

    private UsuarioCreateDTO buildValidUsuarioCreateDTO() {
        return new UsuarioCreateDTO(
                "John",
                "Doe",
                EMAIL,
                "password123",
                "123456789",
                LocalDate.of(1990, 5, 15)
        );
    }

    private String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    // ============================================================
    // POST /login
    // ============================================================

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    class LoginTests {

        @Test
        @DisplayName("Debe retornar 200 OK con tokens y datos de usuario")
        void shouldReturn200WhenLoginIsSuccessful() throws Exception {
            // Arrange
            var request = buildLoginRequest();
            var response = buildAuthResponse();
            when(authService.login(any(LoginRequest.class))).thenReturn(response);

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").value(TOKEN))
                    .andExpect(jsonPath("$.refreshToken").value(REFRESH_TOKEN))
                    .andExpect(jsonPath("$.type").value("Bearer"))
                    .andExpect(jsonPath("$.expiresIn").value(3600))
                    .andExpect(jsonPath("$.nombre").value(NOMBRE))
                    .andExpect(jsonPath("$.email").value(EMAIL))
                    .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));

            verify(authService, times(1)).login(any(LoginRequest.class));
        }

        @Test
        @DisplayName("Debe retornar 400 Bad Request cuando el body está vacío")
        void shouldReturn400WhenBodyIsEmpty() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).login(any());
        }

        @Test
        @DisplayName("Debe delegar el request al servicio tal cual llegó")
        void shouldDelegateRequestToService() throws Exception {
            // Arrange
            var request = buildLoginRequest();
            when(authService.login(request)).thenReturn(buildAuthResponse());

            // Act
            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(toJson(request)));

            // Assert
            verify(authService).login(request);
        }
    }

    // ============================================================
    // POST /register
    // ============================================================

    @Nested
    @DisplayName("POST /api/v1/auth/register")
    class RegisterTests {

        @Test
        @DisplayName("Debe retornar 201 CREATED con tokens cuando el registro es exitoso")
        void shouldReturn201WhenRegisterIsSuccessful() throws Exception {
            // Arrange
            var request = buildValidUsuarioCreateDTO();
            when(authService.register(any(UsuarioCreateDTO.class))).thenReturn(buildAuthResponse());

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.token").value(TOKEN))
                    .andExpect(jsonPath("$.email").value(EMAIL));

            verify(authService, times(1)).register(any(UsuarioCreateDTO.class));
        }

        @Test
        @DisplayName("Debe retornar 400 cuando el email tiene formato inválido")
        void shouldReturn400WhenEmailIsInvalid() throws Exception {
            // Arrange
            var invalidRequest = new UsuarioCreateDTO(
                    "John", "Doe", "no-es-un-email",
                    "password123", "123456789", LocalDate.of(1990, 5, 15)
            );

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(invalidRequest)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).register(any());
        }

        @Test
        @DisplayName("Debe retornar 400 cuando la contraseña tiene menos de 8 caracteres")
        void shouldReturn400WhenPasswordIsTooShort() throws Exception {
            // Arrange
            var invalidRequest = new UsuarioCreateDTO(
                    "John", "Doe", EMAIL,
                    "short", "123456789", LocalDate.of(1990, 5, 15)
            );

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(invalidRequest)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).register(any());
        }

        @Test
        @DisplayName("Debe retornar 400 cuando el nombre está en blanco")
        void shouldReturn400WhenNombreIsBlank() throws Exception {
            // Arrange
            var invalidRequest = new UsuarioCreateDTO(
                    "", "Doe", EMAIL,
                    "password123", "123456789", LocalDate.of(1990, 5, 15)
            );

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(invalidRequest)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).register(any());
        }

        @Test
        @DisplayName("Debe retornar 400 cuando la fecha de nacimiento es futura")
        void shouldReturn400WhenFechaNacimientoIsFuture() throws Exception {
            // Arrange
            var invalidRequest = new UsuarioCreateDTO(
                    "John", "Doe", EMAIL,
                    "password123", "123456789", LocalDate.now().plusDays(1)
            );

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(invalidRequest)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).register(any());
        }

        @Test
        @DisplayName("Debe retornar 400 cuando falta la fecha de nacimiento")
        void shouldReturn400WhenFechaNacimientoIsNull() throws Exception {
            // Arrange
            var invalidRequest = new UsuarioCreateDTO(
                    "John", "Doe", EMAIL,
                    "password123", "123456789", null
            );

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(invalidRequest)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).register(any());
        }
    }

    // ============================================================
    // POST /refresh
    // ============================================================

    @Nested
    @DisplayName("POST /api/v1/auth/refresh")
    class RefreshTests {

        @Test
        @DisplayName("Debe retornar 200 OK con nuevos tokens")
        void shouldReturn200WhenRefreshIsSuccessful() throws Exception {
            // Arrange
            var request = buildRefreshRequest();
            when(authService.refresh(REFRESH_TOKEN)).thenReturn(buildAuthResponse());

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").value(TOKEN));

            verify(authService, times(1)).refresh(REFRESH_TOKEN);
        }

        @Test
        @DisplayName("Debe pasar el refreshToken recibido al servicio")
        void shouldPassRefreshTokenToService() throws Exception {
            // Arrange
            var customToken = "custom-refresh-token";
            var request = new RefreshRequest(customToken);
            when(authService.refresh(customToken)).thenReturn(buildAuthResponse());

            // Act
            mockMvc.perform(post("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(toJson(request)));

            // Assert
            verify(authService).refresh(customToken);
        }
    }

    // ============================================================
    // POST /logout
    // ============================================================

    @Nested
    @DisplayName("POST /api/v1/auth/logout")
    class LogoutTests {

        @Test
        @DisplayName("Debe retornar 204 NO CONTENT cuando el logout es exitoso")
        void shouldReturn204WhenLogoutIsSuccessful() throws Exception {
            // Arrange
            var request = buildRefreshRequest();
            doNothing().when(authService).logout(anyString());

            // Act & Assert
            mockMvc.perform(post("/api/v1/auth/logout")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isNoContent());

            verify(authService, times(1)).logout(REFRESH_TOKEN);
        }

        @Test
        @DisplayName("Debe invocar al servicio con el token exacto recibido")
        void shouldCallServiceWithCorrectToken() throws Exception {
            // Arrange
            var token = "mi-refresh-token-especifico";
            var request = new RefreshRequest(token);

            // Act
            mockMvc.perform(post("/api/v1/auth/logout")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(toJson(request)));

            // Assert
            verify(authService).logout(token);
        }
    }

    // ============================================================
    // Tests directos al controlador (sin MockMvc)
    // ============================================================

    @Nested
    @DisplayName("Tests de unidad directos al controlador")
    class DirectControllerTests {

        @Test
        @DisplayName("login() debe devolver 200 y el body del servicio")
        void loginShouldReturnOkWithBody() {
            var request = buildLoginRequest();
            var expected = buildAuthResponse();
            when(authService.login(request)).thenReturn(expected);

            var result = authController.login(request);

            assertThat(result.getStatusCode().value()).isEqualTo(200);
            assertThat(result.getBody()).isEqualTo(expected);
        }

        @Test
        @DisplayName("register() debe devolver 201 CREATED y el body del servicio")
        void registerShouldReturnCreatedWithBody() {
            var request = buildValidUsuarioCreateDTO();
            var expected = buildAuthResponse();
            when(authService.register(request)).thenReturn(expected);

            var result = authController.register(request);

            assertThat(result.getStatusCode().value()).isEqualTo(201);
            assertThat(result.getBody()).isEqualTo(expected);
        }

        @Test
        @DisplayName("refresh() debe extraer el refreshToken y devolver 200")
        void refreshShouldPassTokenToService() {
            var request = buildRefreshRequest();
            var expected = buildAuthResponse();
            when(authService.refresh(REFRESH_TOKEN)).thenReturn(expected);

            var result = authController.refresh(request);

            assertThat(result.getStatusCode().value()).isEqualTo(200);
            assertThat(result.getBody()).isEqualTo(expected);
            verify(authService).refresh(REFRESH_TOKEN);
        }

        @Test
        @DisplayName("logout() debe devolver 204 sin body")
        void logoutShouldReturnNoContent() {
            var request = buildRefreshRequest();
            doNothing().when(authService).logout(REFRESH_TOKEN);

            var result = authController.logout(request);

            assertThat(result.getStatusCode().value()).isEqualTo(204);
            assertThat(result.getBody()).isNull();
            verify(authService).logout(REFRESH_TOKEN);
        }
    }
}