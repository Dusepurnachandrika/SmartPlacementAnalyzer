package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StudentControllerTest {

    @Mock
    private StudentService studentService;

    @Mock
    private StudentSkillsService studentSkillsService;

    @Mock
    private StudentDashboardService studentDashboardService;

    @Mock
    private StudentSkillRecommendationService studentSkillRecommendationService;

    @Mock
    private StudentLearningRoadmapService studentLearningRoadmapService;

    @Mock
    private StudentLearningProgressService studentLearningProgressService;

    @Mock
    private StudentPlacementAnalyticsService studentPlacementAnalyticsService;

    @InjectMocks
    private StudentController studentController;

    @Test
    void studentResponsePreservesProfileFieldsWithoutSerializingUser() throws JsonProcessingException {
        User user;
        try {
            var constructor = User.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            user = constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not create User test fixture", exception);
        }
        user.setId(8L);
        user.setFullName("Account Name");
        user.setEmail("account@example.com");
        user.setPassword("encoded-password-value");
        user.setRole(UserRole.STUDENT);

        Student student = new Student();
        student.setId(3L);
        student.setFullName("Profile Name");
        student.setEmail("profile@example.com");
        student.setCgpa(new BigDecimal("8.25"));
        student.setUser(user);
        JwtPrincipal principal = new JwtPrincipal(8L, "account@example.com", UserRole.STUDENT);
        when(studentService.getStudentById(3L, principal)).thenReturn(student);

        StudentResponse response = studentController.getStudentById(3L, principal);
        String json = new ObjectMapper().writeValueAsString(response);

        assertEquals(3L, response.id());
        assertEquals("Profile Name", response.fullName());
        assertEquals("profile@example.com", response.email());
        assertEquals(new BigDecimal("8.25"), response.cgpa());
        assertFalse(json.contains("\"user\""));
        assertFalse(json.contains("encoded-password-value"));
        assertFalse(json.contains("password_hash"));
    }

    @Test
    void ownProfileEndpointsUseStudentResponseWithoutExposingAccountDetails() {
        Student student = new Student();
        student.setId(3L);
        student.setFullName("Profile Name");
        student.setEmail("student@example.com");
        student.setPhone("5551234567");
        student.setBranch("Computer Science");
        student.setGraduationYear(2028);
        student.setCgpa(new BigDecimal("8.25"));
        student.setTargetRole("Data Analyst");
        JwtPrincipal principal = new JwtPrincipal(8L, "account@example.com", UserRole.STUDENT);
        StudentProfileUpdateRequest request =
                new StudentProfileUpdateRequest("Profile Name", null, null, null, null);
        when(studentService.getMyProfile(principal)).thenReturn(student);
        when(studentService.updateMyProfile(principal, request)).thenReturn(student);

        StudentResponse readResponse = studentController.getMyProfile(principal);
        StudentResponse updateResponse = studentController.updateMyProfile(request, principal);

        assertEquals("student@example.com", readResponse.email());
        assertEquals("5551234567", readResponse.phone());
        assertEquals("Computer Science", readResponse.branch());
        assertEquals(2028, readResponse.graduationYear());
        assertEquals(new BigDecimal("8.25"), updateResponse.cgpa());
        assertEquals("Data Analyst", readResponse.targetRole());
    }
}
