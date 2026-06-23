package com.bai3.service;

import com.bai3.entity.RefreshToken;
import com.bai3.entity.User;
import com.bai3.repo.RefreshTokenRepository;
import com.bai3.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    @Value("${payment.app.jwtRefreshExpirationMs}")
    private Long refreshTokenDurationMs;

    @Transactional
    public RefreshToken createRefreshToken(Long userId, String deviceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Quy tắc: Nếu thiết bị này đã có một refresh token cũ, ta cập nhật hoặc xóa nó trước khi cấp mới
        refreshTokenRepository.findByUserAndDeviceId(user, deviceId)
                .ifPresent(refreshTokenRepository::delete);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setDeviceId(deviceId != null ? deviceId : UUID.randomUUID().toString());

        return refreshTokenRepository.save(refreshToken);
    }

    /**
     * Tìm refresh token bằng token string
     */
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    /**
     * Xóa refresh token
     */
    @Transactional
    public void deleteRefreshToken(RefreshToken refreshToken) {
        refreshTokenRepository.delete(refreshToken);
    }

    @Transactional
    public void logoutCurrentDevice(Long userId, String deviceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        refreshTokenRepository.deleteByUserAndDeviceId(user, deviceId);
    }

    @Transactional
    public void logoutAllDevices(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        refreshTokenRepository.deleteByUser(user);
    }

    /**
     * PHÁC THẢO CƠ CHẾ TỰ ĐỘNG DỌN DẸP (CLEANUP MECHANISM)
     * Phương thức này sẽ được gọi từ một cấu hình Task Scheduler độc lập nhằm quét
     * và giải phóng các token đã hết hạn, giảm tải cho database hệ thống thanh toán.
     */
    @Transactional
    public int purgeExpiredTokens() {
        Instant now = Instant.now();
        // Thực thi câu lệnh DELETE trực tiếp từ DB dựa trên Query tối ưu index
        return refreshTokenRepository.deleteByExpiryDateBefore(now);
    }
}
