package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    List<Coupon> findAllByOrderByValidUntilDesc();

    long countByValidUntilAfterOrValidUntilIsNull(OffsetDateTime now);
}
