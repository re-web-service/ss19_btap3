package com.bai3.repo;


import com.bai3.entity.RefreshToken;
import com.bai3.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    Optional<RefreshToken> findByUserAndDeviceId(User user, String deviceId);

    @Modifying
    void deleteByUser(User user);

    @Modifying
    void deleteByUserAndDeviceId(User user, String deviceId);

    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.expiryDate < :now")
    int deleteByExpiryDateBefore(Instant now);
}