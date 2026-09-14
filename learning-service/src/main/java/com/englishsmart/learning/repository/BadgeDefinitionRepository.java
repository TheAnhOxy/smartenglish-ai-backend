package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.BadgeDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BadgeDefinitionRepository extends JpaRepository<BadgeDefinition, Long> {

    Optional<BadgeDefinition> findBySlug(String slug);
}
