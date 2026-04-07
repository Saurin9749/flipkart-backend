package com.flipkart.user.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.exception.BusinessException;
import com.flipkart.user.dto.request.LoginRequest;
import com.flipkart.user.dto.request.RegisterRequest;
import com.flipkart.user.dto.response.AuthResponse;
import com.flipkart.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, and token management")
public class AuthController {

    private final UserService userService;

    // ───────── REGISTER USER ─────────

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        AuthResponse response =
                userService.register(request, httpRequest.getRemoteAddr());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful", response));
    }

    // ───────── CREATE ADMIN ─────────

    @PostMapping("/admin/register")
    @Operation(summary = "Create admin user")
    public ResponseEntity<ApiResponse<AuthResponse>> createAdmin(
            @Valid @RequestBody RegisterRequest request) {

        AuthResponse response = userService.createAdmin(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Admin created successfully", response));
    }

    // ───────── LOGIN ─────────

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        AuthResponse response = userService.login(
                request,
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")
        );

        return ResponseEntity.ok(
                ApiResponse.success("Login successful", response));
    }

    // ───────── REFRESH TOKEN ─────────

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @RequestBody Map<String, String> body) {

        AuthResponse response =
                userService.refreshToken(body.get("refreshToken"));

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ───────── LOGOUT ─────────

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, String> body) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BusinessException("MISSING_TOKEN", "Authorization token is missing or invalid");
        }

        String accessToken = authHeader.substring(7);

        userService.logout(userId, body.get("refreshToken"), accessToken);

        return ResponseEntity.ok(
                ApiResponse.success("Logged out successfully", null));
    }

    // ───────── LOGOUT ALL DEVICES ─────────

    @PostMapping("/logout/all")
    @Operation(summary = "Logout from all devices")
    public ResponseEntity<ApiResponse<Void>> logoutAllDevices(
            @RequestHeader("X-User-Id") String userId) {

        userService.logoutAllDevices(userId);

        return ResponseEntity.ok(
                ApiResponse.success("Logged out from all devices", null));
    }
}