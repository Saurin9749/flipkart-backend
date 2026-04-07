package com.flipkart.user.service.impl;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.user.dto.request.*;
import com.flipkart.user.dto.response.*;
import com.flipkart.user.entity.*;
import com.flipkart.user.repository.*;
import com.flipkart.user.service.UserService;
import com.flipkart.user.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    private static final String ACTIVE_SESSION_PREFIX = "active:session:";
    private static final String BLACKLIST_PREFIX = "blacklist:token:";

    // ================= REGISTER =================
    @Override
    public AuthResponse register(RegisterRequest request, String ipAddress) {

        String email = request.getEmail().toLowerCase().trim();

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("EMAIL_EXISTS", "Email already registered");
        }

        User user = User.builder()
                .firstName(request.getFirstName())   // FIXED
                .lastName(request.getLastName())     // FIXED
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .role(UserRole.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .build();

        user = userRepository.save(user);

        String accessToken = jwtUtil.generateAccessToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpirationMillis())
                .build();
    }

    // ================= CREATE ADMIN =================
    @Override
    public AuthResponse createAdmin(RegisterRequest request) {

        String email = request.getEmail().toLowerCase().trim();

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("EMAIL_EXISTS", "Email already registered");
        }

        User admin = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .role(UserRole.ADMIN)
                .status(UserStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .build();

        admin = userRepository.save(admin);

        String token = jwtUtil.generateAccessToken(admin);

        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpirationMillis())
                .build();
    }

    // ================= LOGIN =================
    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, String ip, String agent) {

        String email = request.getEmail().toLowerCase().trim();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BusinessException("INVALID_CREDENTIALS", "Invalid email or password"));

        if (user.getStatus() != UserStatus.ACTIVE)
            throw new BusinessException("ACCOUNT_INACTIVE", "Account not active");

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword()))
            throw new BusinessException("INVALID_CREDENTIALS", "Invalid email or password");

        String sessionKey = ACTIVE_SESSION_PREFIX + user.getId();

        if (redisTemplate.opsForValue().get(sessionKey) != null) {
            // Overwrite existing session instead of blocking — allows re-login from any device
            log.info("Overwriting existing session for userId={}", user.getId());
        }

        String accessToken = jwtUtil.generateAccessToken(user);

        redisTemplate.opsForValue().set(
                sessionKey,
                accessToken,
                jwtUtil.getExpirationMillis(),
                TimeUnit.MILLISECONDS
        );

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpirationMillis())
                .build();
    }

    // ================= LOGOUT =================
    @Override
    public void logout(String userId, String refreshToken, String accessToken) {

        if (accessToken == null || accessToken.isBlank()) {
            throw new BusinessException("MISSING_TOKEN", "Access token required");
        }

        if (refreshToken != null) {
            refreshTokenRepository.findByTokenAndRevokedFalse(refreshToken)
                    .ifPresent(token -> {
                        token.setRevoked(true);
                        token.setRevokedAt(LocalDateTime.now());
                        refreshTokenRepository.save(token);
                    });
        }

        redisTemplate.opsForValue().set(
                BLACKLIST_PREFIX + accessToken,
                "true",
                jwtUtil.getExpirationMillis(),
                TimeUnit.MILLISECONDS
        );

        redisTemplate.delete(ACTIVE_SESSION_PREFIX + userId);
    }

    // ================= LOGOUT ALL =================
    @Override
    public void logoutAllDevices(String userId) {
        redisTemplate.delete(ACTIVE_SESSION_PREFIX + userId);
    }

    // ================= REFRESH =================
    @Override
    public AuthResponse refreshToken(String refreshToken) {

        RefreshToken token = refreshTokenRepository
                .findByTokenAndRevokedFalse(refreshToken)
                .orElseThrow(() ->
                        new BusinessException("INVALID_TOKEN", "Invalid refresh token"));

        if (token.getExpiresAt().isBefore(LocalDateTime.now()))
            throw new BusinessException("TOKEN_EXPIRED", "Refresh token expired");

        User user = token.getUser();

        String newAccessToken = jwtUtil.generateAccessToken(user);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpirationMillis())
                .build();
    }

    // ================= PROFILE =================
    @Override
    public UserResponse getProfile(String userId) {
        return mapToUserResponse(getUser(userId));
    }

    @Override
    public UserResponse updateProfile(String userId, UpdateProfileRequest request) {

        User user = getUser(userId);

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());

        return mapToUserResponse(userRepository.save(user));
    }

    @Override
    public void changePassword(String userId, ChangePasswordRequest request) {

        User user = getUser(userId);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("INVALID_PASSWORD", "Wrong password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    // ================= ADDRESS =================
    @Override
    @Transactional
    public AddressResponse addAddress(String userId, AddressRequest request) {
        User user = getUser(userId);
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            addressRepository.clearDefaultAddress(userId);
        }
        Address address = Address.builder()
                .user(user)
                .fullName(request.getFullName())
                .phoneNumber(request.getPhoneNumber())
                .addressLine1(request.getAddressLine1())
                .addressLine2(request.getAddressLine2())
                .landmark(request.getLandmark())
                .city(request.getCity())
                .state(request.getState())
                .country(request.getCountry())
                .pincode(request.getPincode())
                .type(request.getType() != null ? request.getType() : com.flipkart.user.entity.AddressType.HOME)
                .isDefault(Boolean.TRUE.equals(request.getIsDefault()))
                .build();
        address = addressRepository.save(address);
        return mapToAddressResponse(address);
    }

    @Override
    public List<AddressResponse> getAddresses(String userId) {
        return addressRepository.findByUserIdAndIsActiveTrue(userId).stream()
                .map(this::mapToAddressResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    // ================= ADMIN =================
    @Override
    public PagedResponse<UserResponse> getAllUsers(Pageable pageable) {
        org.springframework.data.domain.Page<User> page = userRepository.findAll(pageable);
        return PagedResponse.<UserResponse>builder()
                .content(page.getContent().stream().map(this::mapToUserResponse).collect(java.util.stream.Collectors.toList()))
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    // ================= HELPERS =================
    private User getUser(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User", "id", userId));
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .build();
    }

    private AddressResponse mapToAddressResponse(Address address) {
        return AddressResponse.builder()
                .id(address.getId())
                .fullName(address.getFullName())
                .phoneNumber(address.getPhoneNumber())
                .addressLine1(address.getAddressLine1())
                .addressLine2(address.getAddressLine2())
                .landmark(address.getLandmark())
                .city(address.getCity())
                .state(address.getState())
                .country(address.getCountry())
                .pincode(address.getPincode())
                .type(address.getType())
                .isDefault(address.getIsDefault())
                .createdAt(address.getCreatedAt())
                .build();
    }

}
