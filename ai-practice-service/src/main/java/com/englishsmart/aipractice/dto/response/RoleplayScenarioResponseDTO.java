package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleplayScenarioResponseDTO {

    private Long id;
    private String aiPersona;
    private String openingLine;
    private String systemPrompt;
    private String cefrLevel;
    private Boolean isPremium;
}
