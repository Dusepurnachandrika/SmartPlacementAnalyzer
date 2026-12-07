package com.smartplacement.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class DevelopmentAdminBootstrapTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void createsFirstAdminWithEncodedPassword() {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        DevelopmentAdminBootstrap bootstrap = bootstrap(passwordEncoder, "admin@example.com", "safe-password-123");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        bootstrap.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User createdUser = userCaptor.getValue();
        assertEquals(UserRole.ADMIN, createdUser.getRole());
        assertTrue(passwordEncoder.matches("safe-password-123", createdUser.getPassword()));
    }

    @Test
    void doesNotCreateAnotherAdminWhenRequestedAccountAlreadyAdmin() {
        User existingAdmin = userWithRole(UserRole.ADMIN);
        DevelopmentAdminBootstrap bootstrap = bootstrap(new BCryptPasswordEncoder(), "admin@example.com", "safe-password-123");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existingAdmin));

        bootstrap.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
        assertEquals(UserRole.ADMIN, existingAdmin.getRole());
    }

    @Test
    void abortsWithoutChangingExistingNonAdminAccount() {
        User existingStudent = userWithRole(UserRole.STUDENT);
        DevelopmentAdminBootstrap bootstrap = bootstrap(new BCryptPasswordEncoder(), "admin@example.com", "safe-password-123");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existingStudent));

        assertThrows(IllegalStateException.class, () -> bootstrap.run(new DefaultApplicationArguments()));

        verify(userRepository, never()).save(any(User.class));
        assertEquals(UserRole.STUDENT, existingStudent.getRole());
    }

    @Test
    void doesNotCreateAdminWhenAnotherAdminAlreadyExists() {
        DevelopmentAdminBootstrap bootstrap = bootstrap(new BCryptPasswordEncoder(), "admin@example.com", "safe-password-123");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(true);

        bootstrap.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void rejectsMissingOrTooShortBootstrapPassword() {
        DevelopmentAdminBootstrap bootstrap = bootstrap(new BCryptPasswordEncoder(), "admin@example.com", "short");

        assertThrows(IllegalStateException.class, () -> bootstrap.run(new DefaultApplicationArguments()));

        verify(userRepository, never()).save(any(User.class));
    }

    private DevelopmentAdminBootstrap bootstrap(
            BCryptPasswordEncoder passwordEncoder,
            String email,
            String password) {
        return new DevelopmentAdminBootstrap(
                userRepository,
                passwordEncoder,
                "Development Admin",
                email,
                password
        );
    }

    private User userWithRole(UserRole role) {
        User user = new User();
        user.setFullName("Existing User");
        user.setEmail("admin@example.com");
        user.setPassword("existing-password-hash");
        user.setRole(role);
        return user;
    }
}
