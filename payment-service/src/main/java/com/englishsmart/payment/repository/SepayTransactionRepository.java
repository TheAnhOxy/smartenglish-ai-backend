package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.SepayTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SepayTransactionRepository extends JpaRepository<SepayTransaction, Long> {

    Optional<SepayTransaction> findBySepayId(Long sepayId);

    List<SepayTransaction> findByExtractedOrderCode(String extractedOrderCode);

    List<SepayTransaction> findAllByOrderByTransactionTimeDesc();

    List<SepayTransaction> findByMatchStatusOrderByTransactionTimeDesc(String matchStatus);
}
