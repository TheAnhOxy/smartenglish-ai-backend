package com.englishsmart.payment;

import com.englishsmart.payment.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.connection.RedisConnectionFactory;

@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/payment_dev",
        "SPRING_DATASOURCE_USERNAME=postgres",
        "SPRING_DATASOURCE_PASSWORD=postgres",
        "JWT_SECRET=testjwtsecretkeywith32charactersminimumlength!",
        "INTERNAL_SECRET=testinternalsecret12345678901234567890",
        "SEPAY_ACCOUNT_NUMBER=123456",
        "SEPAY_ACCOUNT_NAME=Test",
        "SEPAY_WEBHOOK_TOKEN=testtoken",
        "spring.autoconfigure.exclude=" +
                "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration," +
                "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration," +
                "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
})
class PaymentServiceApplicationTests {

    @MockBean
    private OrderRepository orderRepository;

    @MockBean
    private SubscriptionRepository subscriptionRepository;

    @MockBean
    private SubscriptionPlanRepository subscriptionPlanRepository;

    @MockBean
    private CouponRepository couponRepository;

    @MockBean
    private SepayTransactionRepository sepayTransactionRepository;

    @MockBean
    private WebhookEventRepository webhookEventRepository;

    @MockBean
    private InvoiceRepository invoiceRepository;

    @MockBean
    private RedisConnectionFactory redisConnectionFactory;

    @Test
    void contextLoads() {
    }

}
