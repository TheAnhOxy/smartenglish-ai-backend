package com.englishsmart.content.dto.request;

import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiContentUpdateDTO {

    private String title;

    private String content;

    private String definition;

    private String level;

    private List<Map<String, Object>> questions;
}
