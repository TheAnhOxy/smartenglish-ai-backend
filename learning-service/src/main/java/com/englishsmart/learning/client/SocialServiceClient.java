package com.englishsmart.learning.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "social-service", url = "${SOCIAL_SERVICE_URL:http://localhost:8088}")
public interface SocialServiceClient {

    @GetMapping("/social/friends")
    Map<String, Object> getFriends(@RequestParam("userId") Long userId);

    @GetMapping("/social/friends/user/{userId}")
    Map<String, Object> getFriendsByUserId(@PathVariable("userId") Long userId);
}
