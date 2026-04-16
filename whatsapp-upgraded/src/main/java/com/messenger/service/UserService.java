package com.messenger.service;

import com.messenger.dto.*;
import com.messenger.entity.User;
import com.messenger.exception.AuthenticationException;
import com.messenger.exception.DuplicateUserException;
import com.messenger.exception.UserNotFoundException;
import com.messenger.repository.UserRepository;
import com.messenger.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // ── Register ─────────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse registerUser(RegisterRequest request) {
        log.info("Registration attempt: username='{}', email='{}'",
                request.getUsername(), request.getEmail());

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateUserException("Username '" + request.getUsername() + "' is already taken.");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateUserException("Email '" + request.getEmail() + "' is already registered.");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .isActive(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getUsername(), saved.getId());

        log.info("User registered: id={}, username='{}'", saved.getId(), saved.getUsername());
        return toAuthResponse(saved, "Registration successful. Welcome, " + saved.getUsername() + "!", token);
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AuthResponse loginUser(LoginRequest request) {
        log.info("Login attempt: identifier='{}'", request.getUsernameOrEmail());

        User user = userRepository.findByUsernameOrEmail(request.getUsernameOrEmail())
                .orElseThrow(() -> new AuthenticationException("Invalid username/email or password."));

        if (!user.getIsActive()) {
            throw new AuthenticationException("Account is deactivated. Please contact support.");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new AuthenticationException("Invalid username/email or password.");
        }

        // ✅ Generate JWT token
        String token = jwtUtil.generateToken(user.getUsername(), user.getId());

        log.info("Login successful: id={}, username='{}'", user.getId(), user.getUsername());
        return toAuthResponse(user, "Login successful. Welcome back, " + user.getUsername() + "!", token);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public User validateAndGetUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        return toUserResponse(validateAndGetUser(userId));
    }

    private AuthResponse toAuthResponse(User user, String message, String token) {
        return AuthResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .token(token)
                .message(message)
                .loginAt(LocalDateTime.now())
                .build();
    }

    public UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
