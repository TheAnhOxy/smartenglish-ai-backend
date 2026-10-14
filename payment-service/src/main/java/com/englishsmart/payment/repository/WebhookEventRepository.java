package com.englishsmart.payment.repository;

import com.englishsmart.payment.entity.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

    boolean existsByGatewayAndGatewayEventId(String gateway, String gatewayEventId);

    Optional<WebhookEvent> findByGatewayAndGatewayEventId(String gateway, String gatewayEventId);
}
