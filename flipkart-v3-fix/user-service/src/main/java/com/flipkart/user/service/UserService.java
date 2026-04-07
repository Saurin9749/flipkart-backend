package com.flipkart.user.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.user.dto.request.*;
import com.flipkart.user.dto.response.*;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserService {

    // AUTH
    AuthResponse register(RegisterRequest request, String ipAddress);

    AuthResponse createAdmin(RegisterRequest request);

    AuthResponse login(LoginRequest request, String ipAddress, String userAgent);

    AuthResponse refreshToken(String refreshToken);

    void logout(String userId, String refreshToken, String accessToken);

    void logoutAllDevices(String userId);

    // PROFILE
    UserResponse getProfile(String userId);

    UserResponse updateProfile(String userId, UpdateProfileRequest request);

    void changePassword(String userId, ChangePasswordRequest request);

    // ADDRESS
    AddressResponse addAddress(String userId, AddressRequest request);

    List<AddressResponse> getAddresses(String userId);

    // ADMIN
    PagedResponse<UserResponse> getAllUsers(Pageable pageable);
}