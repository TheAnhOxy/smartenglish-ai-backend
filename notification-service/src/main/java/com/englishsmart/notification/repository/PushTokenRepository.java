package com.englishsmart.notification.repository;

import com.englishsmart.notification.entity.PushToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PushTokenRepository extends JpaRepository<PushToken, Long> {
    List<PushToken> findByUserIdAndIsActiveTrue(Long userId);

    Optional<PushToken> findByUserIdAndToken(Long userId, String token);

    Optional<PushToken> findByToken(String token);
}
