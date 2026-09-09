package com.englishsmart.content.repository;

import com.englishsmart.content.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Long> {
    Optional<Topic> findBySlug(String slug);
    Optional<Topic> findByNameEnIgnoreCase(String nameEn);
    Optional<Topic> findByNameViIgnoreCase(String nameVi);
}
