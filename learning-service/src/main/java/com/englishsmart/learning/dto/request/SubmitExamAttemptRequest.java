package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitExamAttemptRequest {

    @Builder.Default
    private Map<String, String> answers = new LinkedHashMap<>();

    @Builder.Default
    private Set<String> bookmarks = new LinkedHashSet<>();

    @Min(0)
    @Builder.Default
    private Integer timeSpentSeconds = 0;

    @Pattern(regexp = "ANDROID|IOS|WEB", message = "Nền tảng phải là ANDROID, IOS hoặc WEB")
    @Builder.Default
    private String platform = "WEB";
}
