package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, String> {

    List<SubscriptionPlan> findAllByOrderBySortOrderAsc();

    List<SubscriptionPlan> findByTargetTypeAndIsActiveTrueOrderBySortOrderAsc(String targetType);

    List<SubscriptionPlan> findByIsActiveTrueOrderBySortOrderAsc();
}
