package com.smartenglish.auth.repository;

import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.entity.VerificationToken;
import com.smartenglish.auth.enums.VerificationPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {

    Optional<VerificationToken> findTopByUserAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
            User user, VerificationPurpose purpose);

    Optional<VerificationToken> findTopByUser_EmailAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
            String email, VerificationPurpose purpose);

    Optional<VerificationToken> findByTokenHashAndPurpose(String tokenHash, VerificationPurpose purpose);
}
