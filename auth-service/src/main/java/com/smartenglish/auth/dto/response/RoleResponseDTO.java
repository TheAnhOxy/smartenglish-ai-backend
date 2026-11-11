package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleResponseDTO {
    private String id;
    private String name;
    private String code;
    private String description;
    private Long userCount;
    private String status;
    private Boolean isSystem;
    private String dataScope;
    private Map<String, Boolean> permissions;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
