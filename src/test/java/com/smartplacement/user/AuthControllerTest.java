package com.smartplacement.user;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.auth.AuthController;
import com.smartplacement.auth.AuthExceptionHandler;
import com.smartplacement.auth.AdminUserController;
import com.smartplacement.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class AuthControllerTest {

    private final UserService userService = org.mockito.Mockito.mock(UserService.class);
    private final JwtTokenService jwtTokenService = org.mockito.Mockito.mock(JwtTokenService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(userService, jwtTokenService),
                        new AdminUserController(userService))
                .setControllerAdvice(new AuthExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void loginReturnsSignedTokenAndSafeUserDetails() throws Exception {
        User user = createUser();
        when(userService.authenticate("student@example.com", "plain-secret")).thenReturn(user);
        when(jwtTokenService.generateToken(user)).thenReturn("signed.jwt.token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(3600L);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.com","password":"plain-secret"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"accessToken\":\"signed.jwt.token\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"role\":\"STUDENT\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("password"))));

        verify(userService).authenticate("student@example.com", "plain-secret");
    }

    @Test
    void loginReturnsUnauthorizedForInvalidCredentials() throws Exception {
        when(userService.authenticate("student@example.com", "wrong-secret"))
                .thenThrow(new com.smartplacement.auth.InvalidCredentialsException());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.com","password":"wrong-secret"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Invalid email or password")));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "COMPANY"})
    void adminAndCompanyCanLoginThroughSharedEndpoint(UserRole role) throws Exception {
        User user = createUser();
        user.setRole(role);
        when(userService.authenticate("student@example.com", "plain-secret")).thenReturn(user);
        when(jwtTokenService.generateToken(user)).thenReturn("signed.jwt.token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(3600L);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.com","password":"plain-secret"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(role.name()));

        verify(userService).authenticate("student@example.com", "plain-secret");
    }

    @Test
    void registrationReturnsEnumerationSafeAcceptedResponse() throws Exception {
        User user = createUser();
        when(userService.registerStudent("Test Student", "student@example.com", "plain-secret"))
                .thenReturn(user);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Student","email":"student@example.com","password":"plain-secret"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(
                        "If registration can be completed, the account is now available."))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userService).registerStudent("Test Student", "student@example.com", "plain-secret");
    }

    @Test
    void duplicateRegistrationReturnsSameEnumerationSafeResponse() throws Exception {
        when(userService.registerStudent("Test Student", "student@example.com", "plain-secret"))
                .thenThrow(new EmailAlreadyRegisteredException("student@example.com"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Student","email":"student@example.com","password":"plain-secret"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(
                        "If registration can be completed, the account is now available."))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void adminCompanyUserCreationReturnsSafeResponse() throws Exception {
        User user = createUser();
        user.setFullName("Test Company");
        user.setEmail("company@example.com");
        user.setRole(UserRole.COMPANY);
        when(userService.createCompanyUser("Test Company", "company@example.com", "plain-secret"))
                .thenReturn(user);

        mockMvc.perform(post("/api/admin/company-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Company","email":"company@example.com","password":"plain-secret"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.fullName").value("Test Company"))
                .andExpect(jsonPath("$.email").value("company@example.com"))
                .andExpect(jsonPath("$.role").value("COMPANY"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        verify(userService).createCompanyUser("Test Company", "company@example.com", "plain-secret");
    }

    @Test
    void adminCompanyUserCreationReturnsConflictForDuplicateEmail() throws Exception {
        when(userService.createCompanyUser("Test Company", "company@example.com", "plain-secret"))
                .thenThrow(new EmailAlreadyRegisteredException("company@example.com"));

        mockMvc.perform(post("/api/admin/company-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Company","email":"company@example.com","password":"plain-secret"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email is already registered"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("company@example.com"))));
    }

    @Test
    void invalidCompanyUserRequestReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/company-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"","email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidLoginRequestReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    private User createUser() {
        User user = new User();
        user.setId(7L);
        user.setFullName("Test Student");
        user.setEmail("student@example.com");
        user.setPassword("$2a$10$not-a-real-password-hash");
        user.setRole(UserRole.STUDENT);
        return user;
    }
}
