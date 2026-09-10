package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherRegistrationResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String identityCard;
    private String education;
    private String certificateType;
    private Integer experienceYears;
    private String specialty;
    private Object proofFiles;
    private String status;
    private String note;
    private OffsetDateTime submittedAt;
    private OffsetDateTime reviewedAt;
    private Long reviewedBy;
}
