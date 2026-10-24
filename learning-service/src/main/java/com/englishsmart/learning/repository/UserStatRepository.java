package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.UserStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserStatRepository extends JpaRepository<UserStat, Long> {

    List<UserStat> findTop10ByOrderByXpThisWeekDesc();

    List<UserStat> findTop10ByOrderByXpTotalDesc();

    List<UserStat> findByUserIdInOrderByXpThisWeekDesc(List<Long> userIds);

    long countByXpThisWeekGreaterThan(Integer xpThisWeek);

    long countByXpTotalGreaterThan(Long xpTotal);
}
