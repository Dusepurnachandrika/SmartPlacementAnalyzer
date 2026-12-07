package com.smartplacement.auth;

import com.smartplacement.user.User;
import com.smartplacement.user.UserService;
import com.smartplacement.security.JwtTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    static final String REGISTRATION_MESSAGE =
            "If registration can be completed, the account is now available.";

    private final UserService userService;
    private final JwtTokenService jwtTokenService;

    public AuthController(UserService userService, JwtTokenService jwtTokenService) {
        this.userService = userService;
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthErrorResponse> register(@Valid @RequestBody RegistrationRequest request) {
        userService.registerStudent(
                request.fullName(),
                request.email(),
                request.password()
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new AuthErrorResponse(REGISTRATION_MESSAGE));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        User user = userService.authenticate(request.email(), request.password());
        return new LoginResponse(
                jwtTokenService.generateToken(user),
                "Bearer",
                jwtTokenService.getExpirationSeconds(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
