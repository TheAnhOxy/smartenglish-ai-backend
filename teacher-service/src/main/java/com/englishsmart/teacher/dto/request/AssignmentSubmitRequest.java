package com.englishsmart.teacher.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentSubmitRequest {

    // Optional in request; populated from JWT subject by ClassController
    private Long studentId;

    private Long referenceResultId;

    // Điểm tự chấm từ client (quiz). Chỉ lưu tham khảo, trạng thái vẫn là SUBMITTED cho tới khi giáo viên chấm.
    private BigDecimal score;

    @Size(max = 20000, message = "Nội dung bài làm không được vượt quá 20000 ký tự")
    private String submissionText;

    @Size(max = 2000, message = "Đường dẫn file không hợp lệ")
    private String attachmentUrl;

    @Size(max = 255, message = "Tên file không được vượt quá 255 ký tự")
    private String attachmentName;
}
