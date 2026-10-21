package com.englishsmart.teacher.service.client;

import com.englishsmart.teacher.dto.response.TeacherQuotaDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeacherQuotaClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.services.payment.url:http://localhost:8085}")
    private String paymentServiceUrl;

    @Value("${app.internal.secret}")
    private String internalSecret;

    /**
     * Tra cứu hạn mức của giáo viên từ payment-service bằng Internal Service Authentication.
     * Nếu không gọi được (payment-service offline hoặc lỗi mạng), trả trạng thái UNAVAILABLE,
     * tuyệt đối không tự ý giả lập Starter plan như dữ liệu thật.
     */
    public TeacherQuotaDTO getTeacherQuota(Long teacherId) {
        if (teacherId == null) {
            return null;
        }

        try {
            String url = paymentServiceUrl + "/payment/teacher/quota?teacherId=" + teacherId;
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Service", internalSecret);
            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

            ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(url, HttpMethod.GET, requestEntity, JsonNode.class);
            JsonNode root = responseEntity.getBody();

            if (root != null) {
                JsonNode data = root.has("data") ? root.get("data") : root;
                TeacherQuotaDTO response = objectMapper.treeToValue(data, TeacherQuotaDTO.class);
                if (response != null && response.getMaxClasses() != null) {
                    log.info("Lấy quota thành công cho teacherId={}: plan={}, maxClasses={}, maxStudents={}",
                            teacherId, response.getPlanCode(), response.getMaxClasses(), response.getMaxStudents());
                    return response;
                }
            }
        } catch (Exception e) {
            log.warn("Không thể kết nối payment-service để lấy quota cho teacherId={}: {}",
                    teacherId, e.getMessage());
        }

        // Trạng thái không xác định khi payment-service lỗi - không trả mock Starter
        return TeacherQuotaDTO.builder()
                .userId(teacherId)
                .status("UNAVAILABLE")
                .planCode("UNKNOWN")
                .planName("Không xác định (Dịch vụ thanh toán không khả dụng)")
                .isPremium(false)
                .maxClasses(null)
                .maxStudents(null)
                .aiQuotaMonthly(null)
                .build();
    }
}
