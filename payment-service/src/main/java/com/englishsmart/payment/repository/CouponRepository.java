package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeIgnoreCase(String code);

    List<Coupon> findAllByOrderByValidUntilDesc();

    long countByValidUntilAfterOrValidUntilIsNull(OffsetDateTime now);
}
