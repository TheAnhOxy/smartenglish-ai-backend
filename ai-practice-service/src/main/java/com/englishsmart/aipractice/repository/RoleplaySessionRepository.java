package com.englishsmart.aipractice.repository;

import com.englishsmart.aipractice.entity.RoleplaySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleplaySessionRepository extends JpaRepository<RoleplaySession, Long> {

    List<RoleplaySession> findByUserId(Long userId);

    Optional<RoleplaySession> findByIdAndUserId(Long id, Long userId);
}
