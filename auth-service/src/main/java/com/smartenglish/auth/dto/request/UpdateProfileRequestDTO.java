package com.smartenglish.auth.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequestDTO {

    private String displayName;
    private String avatarUrl;
    private String phone;
    private String bio;
    private String countryCode;
}
