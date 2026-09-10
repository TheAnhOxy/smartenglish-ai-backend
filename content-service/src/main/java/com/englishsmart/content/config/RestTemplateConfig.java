package com.englishsmart.content.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    @Value("${gemini.timeout.connect-ms:15000}")
    private int connectTimeoutMs;

    @Value("${gemini.timeout.read-ms:180000}")
    private int readTimeoutMs;

    /**
     * RestTemplate cấu hình chuyên dụng cho AI Services & tích hợp API:
     * 1. Timeout đọc 180s (3 phút) đáp ứng tốt khi Gemini phân tích tệp PDF nhiều trang.
     * 2. Ép buộc mã hóa UTF-8 tuyệt đối để không bao giờ bị lỗi font tiếng Việt khi parse dữ liệu AI.
     * 3. Timeout có thể tinh chỉnh linh hoạt qua file .env / application.yml mà không cần sửa code.
     */
    @Bean
    @Primary
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);

        RestTemplate restTemplate = builder
                .requestFactory(() -> factory)
                .setConnectTimeout(Duration.ofMillis(connectTimeoutMs))
                .setReadTimeout(Duration.ofMillis(readTimeoutMs))
                .build();

        // Đảm bảo ưu tiên UTF-8 cho toàn bộ response text/json từ Gemini
        restTemplate.getMessageConverters().removeIf(converter -> converter instanceof StringHttpMessageConverter);
        restTemplate.getMessageConverters().add(0, new StringHttpMessageConverter(StandardCharsets.UTF_8));

        return restTemplate;
    }
}

