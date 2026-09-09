package com.englishsmart.content.config;

// Khi chạy qua API Gateway (cổng 8080), Gateway đã chịu trách nhiệm xử lý CORS tập trung.
// Không cấu hình CORS ở content-service để tránh bị lặp header 'Access-Control-Allow-Origin' kép.
public class CorsConfig {
}
