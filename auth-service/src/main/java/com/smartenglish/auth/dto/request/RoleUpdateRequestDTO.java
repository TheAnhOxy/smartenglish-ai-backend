package com.smartenglish.auth.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleUpdateRequestDTO {

    private String name;

    private String description;

    private String status;

    private String dataScope;

    private Map<String, Boolean> permissions;
}
