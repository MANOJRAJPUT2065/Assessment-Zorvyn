package com.zorvyn.finance.service;

import com.zorvyn.finance.domain.User;
import com.zorvyn.finance.dto.UserRequest;
import com.zorvyn.finance.dto.UserResponse;
import com.zorvyn.finance.dto.UserUpdateRequest;
import com.zorvyn.finance.exception.ApiException;
import com.zorvyn.finance.repository.UserRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/**
 * Encapsulates user management rules such as uniqueness checks, role updates, and self-deactivation protection.
 */
public class UserService {

    private final UserRepository userRepository;
    private final AuthService authService;

    public UserService(UserRepository userRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(authService::toUserResponse)
                .toList();
    }

    @Transactional
    public UserResponse createUser(UserRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "Username already exists.");
        }

        User user = new User();
        user.setUsername(request.username().trim());
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setActive(request.active());

        return authService.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUser(Long userId, UserUpdateRequest request, Long actingUserId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.role() != null) {
            user.setRole(request.role());
        }
        if (request.active() != null) {
            if (actingUserId.equals(user.getId()) && !request.active()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Admins cannot deactivate themselves.");
            }
            user.setActive(request.active());
        }

        return authService.toUserResponse(userRepository.save(user));
    }
}
