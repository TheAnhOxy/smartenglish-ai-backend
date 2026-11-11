package com.smartenglish.auth.repository;

import com.smartenglish.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    /** Hạ các gói trả phí đã hết hạn về FREE (gói trọn đời không có hạn nên không bị ảnh hưởng). */
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value =
            "UPDATE auth.users SET plan = 'free', plan_expires_at = NULL " +
            "WHERE plan IS NOT NULL AND plan NOT IN ('free', 'lifetime') " +
            "AND plan_expires_at IS NOT NULL AND plan_expires_at < now()", nativeQuery = true)
    int downgradeExpiredPlans();

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByPhone(String phone);

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    long countByRole(com.smartenglish.auth.enums.UserRole role);

    // Danh bạ công khai cho cộng đồng: tài khoản đang hoạt động thuộc các vai trò cho phép
    org.springframework.data.domain.Page<User> findByIsActiveTrueAndRoleInAndIdNot(
            java.util.Collection<com.smartenglish.auth.enums.UserRole> roles, Long excludeId,
            org.springframework.data.domain.Pageable pageable);

    org.springframework.data.domain.Page<User> findByIsActiveTrueAndRoleInAndIdNotAndDisplayNameContainingIgnoreCase(
            java.util.Collection<com.smartenglish.auth.enums.UserRole> roles, Long excludeId, String keyword,
            org.springframework.data.domain.Pageable pageable);
}
