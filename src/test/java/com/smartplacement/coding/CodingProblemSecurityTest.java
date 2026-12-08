package com.smartplacement.coding;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.security.JwtTokenService;
import com.smartplacement.security.RestSecurityErrorHandler;
import com.smartplacement.security.SecurityConfig;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CodingProblemController.class)
@Import({
        SecurityConfig.class,
        JwtTokenService.class,
        RestSecurityErrorHandler.class,
        CodingCatalogExceptionHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=a-test-signing-key-with-at-least-32-bytes")
class CodingProblemSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private CodingCatalogService codingCatalogService;

    @Test
    void catalogReadsRequireAuthenticationAndAreStudentOnly() throws Exception {
        when(codingCatalogService.getTopics())
                .thenReturn(List.of(new CodingTopicResponse(1L, "Arrays", "arrays", 3L)));

        mockMvc.perform(get("/api/coding/topics")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Arrays"));

        for (UserRole role : List.of(UserRole.COMPANY, UserRole.ADMIN)) {
            mockMvc.perform(get("/api/coding/topics")
                            .header("Authorization", "Bearer " + tokenFor(role)))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(get("/api/coding/topics"))
                .andExpect(status().isUnauthorized());
    }

    private String tokenFor(UserRole role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("student@example.com");
        when(user.getRole()).thenReturn(role);
        return jwtTokenService.generateToken(user);
    }
}
