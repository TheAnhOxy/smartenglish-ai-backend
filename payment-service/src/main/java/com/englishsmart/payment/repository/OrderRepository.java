package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.Order;
import com.englishsmart.payment.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findAllByOrderByCreatedAtDesc();

    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    java.util.Optional<Order> findByInvoiceNumber(String invoiceNumber);

    java.util.Optional<Order> findByOrderCode(String orderCode);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderCode = :orderCode")
    java.util.Optional<Order> findByOrderCodeForUpdate(@Param("orderCode") String orderCode);

    java.util.Optional<Order> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT COALESCE(SUM(o.amountFinal), 0) FROM Order o WHERE o.status = :status AND o.createdAt >= :startDate AND o.createdAt < :endDate")
    BigDecimal sumRevenueBetween(@Param("status") OrderStatus status, @Param("startDate") OffsetDateTime startDate, @Param("endDate") OffsetDateTime endDate);

    @Query("SELECT COALESCE(SUM(o.amountFinal), 0) FROM Order o WHERE o.status = :status AND o.createdAt >= :startDate")
    BigDecimal sumRevenueSince(@Param("status") OrderStatus status, @Param("startDate") OffsetDateTime startDate);
}
