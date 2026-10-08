package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminFeatureUsageDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String feature;
    private String label;
    private Integer percent;
    private Long uniqueUsers;
}
