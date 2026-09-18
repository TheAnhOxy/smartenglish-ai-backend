package com.englishsmart.teacher.dto.response;

import com.englishsmart.teacher.enums.ClassMemberRole;
import com.englishsmart.teacher.enums.ClassMemberStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassMemberResponse {
    private Long classId;
    private Long userId;
    private String userName;
    private String userEmail;
    private String userAvatar;
    private ClassMemberRole role;
    private OffsetDateTime joinedAt;
    private ClassMemberStatus status;
    private BigDecimal avgScore;
    private Integer progress;
    private String lastSeen;
}
