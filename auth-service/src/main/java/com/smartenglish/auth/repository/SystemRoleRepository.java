package com.smartenglish.auth.repository;

import com.smartenglish.auth.entity.SystemRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SystemRoleRepository extends JpaRepository<SystemRole, String> {

    Optional<SystemRole> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<SystemRole> findAllByOrderByIsSystemDescCreatedAtAsc();
}
