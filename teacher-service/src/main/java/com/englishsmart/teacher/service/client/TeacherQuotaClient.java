package com.englishsmart.teacher.service.client;

import com.englishsmart.teacher.dto.response.TeacherQuotaDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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

    /**
     * Tra cứu hạn mức của giáo viên từ payment-service.
     * Nếu không gọi được (payment-service offline hoặc lỗi mạng), fallback về Starter plan hạn mức chuẩn.
     */
    public TeacherQuotaDTO getTeacherQuota(Long teacherId) {
        if (teacherId == null) {
            return TeacherQuotaDTO.defaultStarterQuota(null);
        }

        try {
            String url = paymentServiceUrl + "/payment/teacher/quota?teacherId=" + teacherId;
            JsonNode root = restTemplate.getForObject(url, JsonNode.class);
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
            log.warn("Không thể kết nối payment-service để lấy quota cho teacherId={}: {}. Sử dụng hạn mức Starter mặc định.",
                    teacherId, e.getMessage());
        }

        return TeacherQuotaDTO.defaultStarterQuota(teacherId);
    }
}
