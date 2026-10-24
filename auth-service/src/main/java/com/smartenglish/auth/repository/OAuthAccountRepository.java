package com.smartenglish.auth.repository;

import com.smartenglish.auth.entity.OAuthAccount;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.OAuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OAuthAccountRepository extends JpaRepository<OAuthAccount, Long> {

    Optional<OAuthAccount> findByProviderAndProviderUid(OAuthProvider provider, String providerUid);

    Optional<OAuthAccount> findByUserAndProvider(User user, OAuthProvider provider);
}
