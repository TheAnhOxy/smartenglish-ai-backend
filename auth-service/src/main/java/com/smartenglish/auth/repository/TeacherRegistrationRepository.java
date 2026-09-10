package com.smartenglish.auth.repository;

import com.smartenglish.auth.entity.TeacherRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeacherRegistrationRepository extends JpaRepository<TeacherRegistration, Long>, JpaSpecificationExecutor<TeacherRegistration> {

    Optional<TeacherRegistration> findByEmail(String email);

    long countByStatus(String status);
}
