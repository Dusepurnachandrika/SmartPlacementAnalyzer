package com.smartplacement.user;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev & !prod & !production")
@ConditionalOnProperty(prefix = "app.bootstrap.admin", name = "enabled", havingValue = "true")
public class DevelopmentAdminBootstrap implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DevelopmentAdminBootstrap.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String fullName;
    private final String email;
    private final String rawPassword;

    public DevelopmentAdminBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${BOOTSTRAP_ADMIN_FULL_NAME:}") String fullName,
            @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email,
            @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String rawPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.fullName = fullName;
        this.email = email;
        this.rawPassword = rawPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        validateConfiguration();

        Optional<User> userWithEmail = userRepository.findByEmail(email);
        if (userWithEmail.isPresent()) {
            if (userWithEmail.get().getRole() == UserRole.ADMIN) {
                logger.info("Admin bootstrap skipped: the requested ADMIN account already exists.");
                return;
            }
            throw new IllegalStateException(
                    "Admin bootstrap aborted: the configured email belongs to a non-ADMIN account. No account was changed.");
        }

        if (userRepository.existsByRole(UserRole.ADMIN)) {
            logger.info("Admin bootstrap skipped: an ADMIN account already exists.");
            return;
        }

        User admin = new User();
        admin.setFullName(fullName);
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(rawPassword));
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);

        logger.info("Development ADMIN account created. No credentials were logged.");
    }

    private void validateConfiguration() {
        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || rawPassword == null || rawPassword.isBlank()
                || rawPassword.length() < 8
                || rawPassword.length() > 72) {
            throw new IllegalStateException(
                    "Admin bootstrap requires a full name, email, and password between 8 and 72 characters from environment variables.");
        }
    }
}
