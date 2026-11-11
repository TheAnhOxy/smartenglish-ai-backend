package com.smartenglish.auth;

import com.smartenglish.auth.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.connection.RedisConnectionFactory;

@SpringBootTest(properties = {
        "JWT_SECRET=testjwtsecretkeywith32charactersminimumlength!",
        "INTERNAL_SECRET=testinternalsecret12345678901234567890",
        "spring.autoconfigure.exclude=" +
                "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration," +
                "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration," +
                "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
})
class AuthServiceApplicationTests {

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private SystemRoleRepository systemRoleRepository;

    @MockBean
    private TeacherRegistrationRepository teacherRegistrationRepository;

    @MockBean
    private AdminAuditLogRepository adminAuditLogRepository;

    @MockBean
    private VerificationTokenRepository verificationTokenRepository;

    @MockBean
    private OAuthAccountRepository oAuthAccountRepository;

    @MockBean
    private RedisConnectionFactory redisConnectionFactory;

    @Test
    void contextLoads() {
    }

}
