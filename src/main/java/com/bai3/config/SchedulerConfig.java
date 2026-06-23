package com.bai3.config;

import com.bai3.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class SchedulerConfig {

    private final RefreshTokenService refreshTokenService;

    /**
     * Run every 6 hours to delete expired refresh tokens
     * Cron expression: every 6 hours
     */
    @Scheduled(cron = "0 0 */6 * * *")
    public void cleanupExpiredTokens() {
        try {
            int deletedCount = refreshTokenService.purgeExpiredTokens();
            log.info("Cleanup task completed. Deleted {} expired refresh tokens", deletedCount);
        } catch (Exception e) {
            log.error("Error during cleanup of expired tokens", e);
        }
    }
}

