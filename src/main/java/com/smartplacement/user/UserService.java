package com.smartplacement.user;

import com.smartplacement.auth.InvalidCredentialsException;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final String dummyPasswordHash;

    public UserService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public User registerStudent(String fullName, String email, String rawPassword) {
        ensureEmailAvailable(email);

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(UserRole.STUDENT);

        User savedUser = userRepository.save(user);

        Student student = new Student();
        student.setFullName(fullName);
        student.setEmail(email);
        student.setUser(savedUser);
        studentRepository.save(student);

        return savedUser;
    }

    @Transactional
    public User createCompanyUser(String fullName, String email, String rawPassword) {
        ensureEmailAvailable(email);

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(UserRole.COMPANY);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User authenticate(String email, String rawPassword) {
        Optional<User> user = userRepository.findByEmail(email);
        String passwordHash = user.map(User::getPassword).orElse(dummyPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(rawPassword, passwordHash);
        if (user.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return user.get();
    }

    private void ensureEmailAvailable(String email) {
        if (userRepository.existsByEmail(email) || studentRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }
    }
}
