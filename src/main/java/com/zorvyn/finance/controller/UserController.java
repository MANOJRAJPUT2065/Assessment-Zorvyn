package com.zorvyn.finance.controller;

import com.zorvyn.finance.domain.Role;
import com.zorvyn.finance.dto.UserRequest;
import com.zorvyn.finance.dto.UserResponse;
import com.zorvyn.finance.dto.UserUpdateRequest;
import com.zorvyn.finance.security.CurrentUser;
import com.zorvyn.finance.security.RequestUser;
import com.zorvyn.finance.service.AuthorizationService;
import com.zorvyn.finance.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
/**
 * Admin-only user management endpoints.
 */
public class UserController {

    private final UserService userService;
    private final AuthorizationService authorizationService;

    public UserController(UserService userService, AuthorizationService authorizationService) {
        this.userService = userService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public List<UserResponse> getUsers(@CurrentUser RequestUser user) {
        authorizationService.requireAnyRole(user, Role.ADMIN);
        return userService.getAllUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@CurrentUser RequestUser user, @Valid @RequestBody UserRequest request) {
        authorizationService.requireAnyRole(user, Role.ADMIN);
        return userService.createUser(request);
    }

    @PatchMapping("/{userId}")
    public UserResponse updateUser(
            @CurrentUser RequestUser user,
            @PathVariable Long userId,
            @Valid @RequestBody UserUpdateRequest request
    ) {
        authorizationService.requireAnyRole(user, Role.ADMIN);
        return userService.updateUser(userId, request, user.id());
    }
}
