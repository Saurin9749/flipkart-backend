package com.flipkart.user.controller;

import com.flipkart.common.dto.ApiResponse;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.user.dto.request.AddressRequest;
import com.flipkart.user.dto.request.ChangePasswordRequest;
import com.flipkart.user.dto.request.UpdateProfileRequest;
import com.flipkart.user.dto.response.AddressResponse;
import com.flipkart.user.dto.response.UserResponse;
import com.flipkart.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile and address management")
public class UserController {

    private final UserService userService;

    // ───────── PROFILE ─────────

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile(
            @RequestHeader(name = "X-User-Id") String userId) {

        return ResponseEntity.ok(
                ApiResponse.success(userService.getProfile(userId))
        );
    }

    @PutMapping("/me")
    @Operation(summary = "Update profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @RequestHeader(name = "X-User-Id") String userId,
            @Valid @RequestBody UpdateProfileRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Profile updated",
                        userService.updateProfile(userId, request)
                )
        );
    }

    @PatchMapping("/me/password")
    @Operation(summary = "Change password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @RequestHeader(name = "X-User-Id") String userId,
            @Valid @RequestBody ChangePasswordRequest request) {

        userService.changePassword(userId, request);

        return ResponseEntity.ok(
                ApiResponse.success("Password changed successfully", null)
        );
    }

    // ───────── ADDRESS ─────────

    @GetMapping("/me/addresses")
    @Operation(summary = "Get all addresses")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> getAddresses(
            @RequestHeader(name = "X-User-Id") String userId) {

        return ResponseEntity.ok(
                ApiResponse.success(userService.getAddresses(userId))
        );
    }

    @PostMapping("/me/addresses")
    @Operation(summary = "Add address")
    public ResponseEntity<ApiResponse<AddressResponse>> addAddress(
            @RequestHeader(name = "X-User-Id") String userId,
            @Valid @RequestBody AddressRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Address added",
                        userService.addAddress(userId, request)
                ));
    }

    // ───────── ADMIN ─────────

    @GetMapping("/admin")
    @Operation(summary = "Get all users")
    public ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> getAllUsers(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        return ResponseEntity.ok(
                ApiResponse.success(
                        userService.getAllUsers(PageRequest.of(page, size, sort))
                )
        );
    }
}