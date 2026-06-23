package com.bai3.controller;

import com.bai3.dto.LoginRequest;
import com.bai3.dto.RegisterRequest;
import com.bai3.dto.RefreshTokenRequest;
import com.bai3.dto.TokenResponse;
import com.bai3.entity.User;
import com.bai3.service.AuthService;
import com.bai3.service.RefreshTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    /**
     * Endpoint: Đăng ký tài khoản mới
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            TokenResponse response = authService.register(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    /**
     * Endpoint: Đăng nhập
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            TokenResponse response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    /**
     * Endpoint: Refresh access token
     */
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        try {
            TokenResponse response = authService.refreshAccessToken(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    /**
     * Endpoint: Đăng xuất thiết bị hiện tại
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logoutCurrentDevice(
            @AuthenticationPrincipal User user,
            @RequestHeader(value = "X-Device-ID", required = false) String deviceId) {

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("User not authenticated"));
        }

        if (deviceId == null || deviceId.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Device ID is required"));
        }

        refreshTokenService.logoutCurrentDevice(user.getId(), deviceId);
        return ResponseEntity.ok(new MessageResponse("Logged out successfully from current device."));
    }

    /**
     * Endpoint: Đăng xuất TẤT CẢ các thiết bị
     */
    @PostMapping("/logoutAllDevices")
    public ResponseEntity<?> logoutAllDevices(@AuthenticationPrincipal User user) {

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("User not authenticated"));
        }

        refreshTokenService.logoutAllDevices(user.getId());
        return ResponseEntity.ok(new MessageResponse("Logged out successfully from all devices."));
    }

    // Helper classes
    public static class ErrorResponse {
        public String error;
        public ErrorResponse(String error) {
            this.error = error;
        }
    }

    public static class MessageResponse {
        public String message;
        public MessageResponse(String message) {
            this.message = message;
        }
    }
}
