package com.englishsmart.aipractice.repository;

import com.englishsmart.aipractice.entity.Scan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScanRepository extends JpaRepository<Scan, Long> {

    List<Scan> findByUserIdOrderByCreatedAtDesc(Long userId);
}
