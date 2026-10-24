package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.DailyLearningStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DailyLearningStatRepository extends JpaRepository<DailyLearningStat, Object> {

    List<DailyLearningStat> findByUserIdAndStatDateBetweenOrderByStatDateAsc(
            Long userId, LocalDate startDate, LocalDate endDate);

    List<DailyLearningStat> findByUserIdOrderByStatDateDesc(Long userId);
}
