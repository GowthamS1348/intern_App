package com.messenger.controller;

import com.messenger.dto.*;
import com.messenger.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Register and login – returns JWT token")
public class AuthController {

    private final UserService userService;

    // POST /api/auth/register
    @PostMapping("/register")
    @Operation(summary = "Register a new user",
               description = "Creates account and returns a JWT token.")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        log.info("POST /api/auth/register – username='{}'", request.getUsername());
        AuthResponse response = userService.registerUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User registered successfully.", response));
    }

    // POST /api/auth/login
    @PostMapping("/login")
    @Operation(summary = "Login",
               description = "Authenticates user and returns a JWT token.")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        log.info("POST /api/auth/login – identifier='{}'", request.getUsernameOrEmail());
        AuthResponse response = userService.loginUser(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful.", response));
    }
}
