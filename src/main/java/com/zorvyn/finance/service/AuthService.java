package com.zorvyn.finance.service;

import com.zorvyn.finance.domain.AuthToken;
import com.zorvyn.finance.domain.User;
import com.zorvyn.finance.dto.LoginRequest;
import com.zorvyn.finance.dto.LoginResponse;
import com.zorvyn.finance.dto.UserResponse;
import com.zorvyn.finance.exception.ApiException;
import com.zorvyn.finance.repository.AuthTokenRepository;
import com.zorvyn.finance.repository.UserRepository;
import com.zorvyn.finance.security.RequestUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/**
 * Handles the lightweight authentication flow used in this assessment.
 * The service issues one active token per user and resolves the current request user from the bearer token.
 */
public class AuthService {

    private final UserRepository userRepository;
    private final AuthTokenRepository authTokenRepository;

    public AuthService(UserRepository userRepository, AuthTokenRepository authTokenRepository) {
        this.userRepository = userRepository;
        this.authTokenRepository = authTokenRepository;
    }

    /**
     * Logs a seeded or created user into the system by issuing a fresh bearer token.
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsernameIgnoreCase(request.username().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Inactive users cannot log in.");
        }

        // Keep a single active token per user to make the demo flow deterministic.
        authTokenRepository.deleteByUser(user);

        AuthToken authToken = new AuthToken();
        authToken.setToken(UUID.randomUUID().toString() + "-" + UUID.randomUUID());
        authToken.setUser(user);
        authTokenRepository.save(authToken);

        return new LoginResponse(authToken.getToken(), "Bearer", toUserResponse(user));
    }

    /**
     * Resolves the bearer token from the current request and converts it into a compact request user object.
     */
    @Transactional(readOnly = true)
    public RequestUser requireAuthenticatedUser(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header.");
        }

        String tokenValue = header.substring("Bearer ".length()).trim();
        AuthToken authToken = authTokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired token."));

        User user = authToken.getUser();
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Inactive users cannot access the API.");
        }

        return new RequestUser(user.getId(), user.getUsername(), user.getFullName(), user.getRole(), user.isActive());
    }

    public UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
