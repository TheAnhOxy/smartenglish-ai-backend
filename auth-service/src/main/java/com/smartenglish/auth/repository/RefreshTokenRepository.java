package com.smartenglish.auth.repository;

import com.smartenglish.auth.entity.RefreshToken;
import com.smartenglish.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHashAndRevokedAtIsNull(String tokenHash);

    /** Các phiên còn hiệu lực của một người dùng, mới dùng gần nhất trước. */
    java.util.List<RefreshToken> findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByLastUsedAtDesc(
            Long userId, java.time.OffsetDateTime now);

    Optional<RefreshToken> findByIdAndUser_Id(Long id, Long userId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE RefreshToken t SET t.revokedAt = :now " +
            "WHERE t.user.id = :userId AND t.revokedAt IS NULL AND (:keepId IS NULL OR t.id <> :keepId)")
    int revokeAllForUserExcept(@org.springframework.data.repository.query.Param("userId") Long userId,
                               @org.springframework.data.repository.query.Param("keepId") Long keepId,
                               @org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now);

    void deleteByUser(User user);
}
