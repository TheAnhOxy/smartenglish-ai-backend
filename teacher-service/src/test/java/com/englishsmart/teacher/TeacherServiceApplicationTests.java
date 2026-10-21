package com.englishsmart.teacher;

import com.englishsmart.teacher.repository.*;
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
class TeacherServiceApplicationTests {

    @MockBean
    private ClassRepository classRepository;

    @MockBean
    private ClassMemberRepository classMemberRepository;

    @MockBean
    private AssignmentRepository assignmentRepository;

    @MockBean
    private AssignmentSubmissionRepository assignmentSubmissionRepository;

    @MockBean
    private RedisConnectionFactory redisConnectionFactory;

    @Test
    void contextLoads() {
    }

}
