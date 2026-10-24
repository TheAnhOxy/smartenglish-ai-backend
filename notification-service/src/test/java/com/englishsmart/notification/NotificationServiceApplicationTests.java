package com.englishsmart.notification;

import com.englishsmart.notification.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.connection.RedisConnectionFactory;

@SpringBootTest(properties = {
        "DATABASE_URL=jdbc:postgresql://localhost:5432/notification_dev",
        "DATABASE_USERNAME=postgres",
        "DATABASE_PASSWORD=postgres",
        "JWT_SECRET=testjwtsecretkeywith32charactersminimumlength!",
        "INTERNAL_SECRET=testinternalsecret12345678901234567890",
        "SPRING_MAIL_HOST=localhost",
        "SPRING_MAIL_PORT=587",
        "SPRING_MAIL_USERNAME=test",
        "SPRING_MAIL_PASSWORD=test",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=" +
                "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration," +
                "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration," +
                "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
})
class NotificationServiceApplicationTests {

    @MockBean
    private ProcessedEventRepository processedEventRepository;

    @MockBean
    private DeliveryAttemptRepository deliveryAttemptRepository;

    @MockBean
    private NotificationEventRepository notificationEventRepository;

    @MockBean
    private NotificationRepository notificationRepository;

    @MockBean
    private NotificationTemplateRepository notificationTemplateRepository;

    @MockBean
    private NotificationUserSettingRepository notificationUserSettingRepository;

    @MockBean
    private PushTokenRepository pushTokenRepository;

    @MockBean
    private ScheduledNotificationRepository scheduledNotificationRepository;

    @MockBean
    private UserActivityLogRepository userActivityLogRepository;

    @MockBean
    private RedisConnectionFactory redisConnectionFactory;

    @Test
    void contextLoads() {
    }

}
