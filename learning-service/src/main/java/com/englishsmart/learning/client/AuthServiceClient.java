package com.englishsmart.learning.client;

import com.englishsmart.learning.client.dto.ClientApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "auth-service", url = "${AUTH_SERVICE_URL:http://localhost:8081}")
public interface AuthServiceClient {

    @GetMapping("/users/me")
    ClientApiResponse<Map<String, Object>> getUserProfile(@RequestParam("userId") Long userId);
}
