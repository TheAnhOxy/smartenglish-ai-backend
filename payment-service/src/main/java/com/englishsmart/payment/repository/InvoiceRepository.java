package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findAllByOrderByCreatedAtDesc();

    Optional<Invoice> findByOrderId(Long orderId);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    Optional<Invoice> findByCqtAuthCode(String cqtAuthCode);

    List<Invoice> findByCustomerNameContainingIgnoreCaseOrCustomerEmailContainingIgnoreCaseOrCustomerPhoneContaining(
            String name, String email, String phone);

    @Query("SELECT i FROM Invoice i WHERE (:status IS NULL OR i.status = :status) " +
           "AND (:cqtStatus IS NULL OR i.cqtStatus = :cqtStatus) " +
           "AND (:startDate IS NULL OR i.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR i.createdAt <= :endDate) " +
           "ORDER BY i.createdAt DESC")
    List<Invoice> filterInvoices(@Param("status") String status,
                                 @Param("cqtStatus") String cqtStatus,
                                 @Param("startDate") OffsetDateTime startDate,
                                 @Param("endDate") OffsetDateTime endDate);
}
