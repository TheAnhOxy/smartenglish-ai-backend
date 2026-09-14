package com.englishsmart.content.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Slf4j
@Configuration
public class AwsS3Config {

    @Value("${aws.s3.access-key:}")
    private String accessKey;

    @Value("${aws.s3.secret-key:}")
    private String secretKey;

    @Value("${aws.s3.region:ap-southeast-1}")
    private String region;

    @Bean
    public S3Client s3Client() {
        if (StringUtils.hasText(accessKey) && StringUtils.hasText(secretKey)) {
            try {
                log.info("Khởi tạo AWS S3 Client thành công với Region: {}", region);
                AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey.trim(), secretKey.trim());
                return S3Client.builder()
                        .region(Region.of(region.trim()))
                        .credentialsProvider(StaticCredentialsProvider.create(credentials))
                        .build();
            } catch (Exception e) {
                log.error("Lỗi khi tạo AWS S3 Client: {}", e.getMessage(), e);
                return null;
            }
        }
        log.warn("AWS S3 Credentials chưa được cung cấp trong .env (AWS_ACCESS_KEY_ID hoặc AWS_SECRET_ACCESS_KEY đang trống).");
        return null;
    }
}
