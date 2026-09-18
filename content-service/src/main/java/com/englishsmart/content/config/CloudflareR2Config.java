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

import java.net.URI;

@Slf4j
@Configuration
public class CloudflareR2Config {

    @Value("${cloudflare.r2.account-id:}")
    private String accountId;

    @Value("${cloudflare.r2.access-key:}")
    private String accessKey;

    @Value("${cloudflare.r2.secret-key:}")
    private String secretKey;

    /**
     * Khởi tạo S3Client kết nối tới Cloudflare R2 thông qua S3-compatible API
     */
    @Bean(name = "cloudflareR2Client")
    public S3Client cloudflareR2Client() {
        if (StringUtils.hasText(accountId) && StringUtils.hasText(accessKey) && StringUtils.hasText(secretKey)) {
            try {
                String endpointUrl = String.format("https://%s.r2.cloudflarestorage.com", accountId.trim());
                log.info("Khởi tạo Cloudflare R2 S3Client thành công với Endpoint: {}", endpointUrl);

                AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey.trim(), secretKey.trim());

                return S3Client.builder()
                        .endpointOverride(URI.create(endpointUrl))
                        .region(Region.of("auto"))
                        .credentialsProvider(StaticCredentialsProvider.create(credentials))
                        .build();
            } catch (Exception e) {
                log.error("Lỗi khi tạo Cloudflare R2 S3Client: {}", e.getMessage(), e);
                return null;
            }
        }
        log.warn("Cloudflare R2 Credentials chưa được cung cấp trong .env (CLOUDFLARE_R2_ACCESS_KEY_ID hoặc CLOUDFLARE_R2_SECRET_ACCESS_KEY đang trống).");
        return null;
    }
}
