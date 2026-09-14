package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.entity.LessonProgressId;
import com.englishsmart.learning.enums.LessonProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonProgressRepository extends JpaRepository<LessonProgress, LessonProgressId> {

    Optional<LessonProgress> findByUserIdAndLessonId(Long userId, Long lessonId);

    List<LessonProgress> findByUserId(Long userId);

    List<LessonProgress> findByUserIdAndStatus(Long userId, LessonProgressStatus status);
}
