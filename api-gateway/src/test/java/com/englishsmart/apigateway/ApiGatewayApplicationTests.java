package com.englishsmart.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "jwt.secret=test_jwt_secret_for_spring_boot_context_loading_32chars")
class ApiGatewayApplicationTests {

    @Test
    void contextLoads() {
    }

}
