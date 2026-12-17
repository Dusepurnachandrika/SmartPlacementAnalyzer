package com.smartplacement.jobfinder;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.security.JwtTokenService;
import com.smartplacement.security.RestSecurityErrorHandler;
import com.smartplacement.security.SecurityConfig;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ExternalOpportunityController.class)
@Import({
        SecurityConfig.class,
        JwtTokenService.class,
        RestSecurityErrorHandler.class,
        ExternalOpportunityExceptionHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=a-test-signing-key-with-at-least-32-bytes")
class ExternalOpportunitySecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private HimalayasOpportunityService opportunityService;

    @Test
    void endpointRequiresStudentRole() throws Exception {
        mockMvc.perform(get("/api/students/me/external-opportunities").queryParam("role", "Java"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", "Java")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", "Java")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isForbidden());
    }

    private String tokenFor(UserRole role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("account@example.com");
        when(user.getRole()).thenReturn(role);
        return jwtTokenService.generateToken(user);
    }
}
