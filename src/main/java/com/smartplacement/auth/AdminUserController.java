package com.smartplacement.auth;

import com.smartplacement.user.User;
import com.smartplacement.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/company-users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse createCompanyUser(@Valid @RequestBody RegistrationRequest request) {
        User user = userService.createCompanyUser(
                request.fullName(),
                request.email(),
                request.password());
        return new RegistrationResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
