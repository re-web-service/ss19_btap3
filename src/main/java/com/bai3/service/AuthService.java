package com.bai3.service;

import com.bai3.dto.LoginRequest;
import com.bai3.dto.RegisterRequest;
import com.bai3.dto.RefreshTokenRequest;
import com.bai3.dto.TokenResponse;
import com.bai3.entity.RefreshToken;
import com.bai3.entity.User;
import com.bai3.repo.UserRepository;
import com.bai3.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;

    /**
     * Đăng ký tài khoản mới
     */
    public TokenResponse register(RegisterRequest request) {
        // Kiểm tra username đã tồn tại
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        // Kiểm tra email đã tồn tại
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        // Tạo user mới
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setEnabled(true);

        User savedUser = userRepository.save(user);
        log.info("User registered successfully: {}", savedUser.getUsername());

        // Tạo tokens
        String accessToken = jwtTokenProvider.generateAccessToken(savedUser);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(
                savedUser.getId(),
                UUID.randomUUID().toString()
        );

        return createTokenResponse(savedUser, accessToken, refreshToken.getToken());
    }

    /**
     * Đăng nhập
     */
    public TokenResponse login(LoginRequest request) {
        try {
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );

            User user = userRepository.findByUsername(request.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Generate tokens
            String accessToken = jwtTokenProvider.generateAccessToken(user);
            String deviceId = request.getDeviceId() != null ? request.getDeviceId() : UUID.randomUUID().toString();
            RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId(), deviceId);

            log.info("User logged in successfully: {}", user.getUsername());
            return createTokenResponse(user, accessToken, refreshToken.getToken());
        } catch (Exception e) {
            log.error("Authentication failed: {}", e.getMessage());
            throw new RuntimeException("Invalid username or password");
        }
    }

    /**
     * Refresh access token bằng refresh token
     */
    public TokenResponse refreshAccessToken(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenService.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new RuntimeException("Invalid refresh token"));

        // Kiểm tra hết hạn
        if (refreshToken.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenService.deleteRefreshToken(refreshToken);
            throw new RuntimeException("Refresh token expired");
        }

        User user = refreshToken.getUser();
        String newAccessToken = jwtTokenProvider.generateAccessToken(user);

        log.info("Access token refreshed for user: {}", user.getUsername());
        return createTokenResponse(user, newAccessToken, refreshToken.getToken());
    }

    /**
     * Tạo TokenResponse object
     */
    private TokenResponse createTokenResponse(User user, String accessToken, String refreshToken) {
        TokenResponse response = new TokenResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setTokenType("Bearer");
        response.setExpiresIn(86400L); // 24 hours in seconds
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        return response;
    }
}

