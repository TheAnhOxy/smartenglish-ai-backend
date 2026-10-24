package com.englishsmart.content.repository;

import com.englishsmart.content.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Long> {
    Optional<Topic> findBySlug(String slug);
    Optional<Topic> findByNameEnIgnoreCase(String nameEn);
    Optional<Topic> findByNameViIgnoreCase(String nameVi);

    @Modifying
    @Transactional
    @Query(value = "UPDATE content.topics SET word_count = (SELECT COUNT(*) FROM content.words WHERE content.words.topic_id = content.topics.id AND content.words.deleted_at IS NULL) WHERE id = :topicId", nativeQuery = true)
    void updateWordCountByTopicId(@Param("topicId") Long topicId);

    @Modifying
    @Transactional
    @Query(value = "UPDATE content.topics SET word_count = (SELECT COUNT(*) FROM content.words WHERE content.words.topic_id = content.topics.id AND content.words.deleted_at IS NULL) WHERE id IN (:topicIds)", nativeQuery = true)
    void updateWordCountsByTopicIds(@Param("topicIds") Collection<Long> topicIds);

    @Modifying
    @Transactional
    @Query(value = "UPDATE content.topics SET word_count = (SELECT COUNT(*) FROM content.words WHERE content.words.topic_id = content.topics.id AND content.words.deleted_at IS NULL)", nativeQuery = true)
    void updateAllWordCounts();
}
