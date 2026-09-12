package com.englishsmart.aipractice.converter;

import com.englishsmart.aipractice.dto.response.*;
import com.englishsmart.aipractice.entity.*;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AiPracticeConverter {

    private final ModelMapper modelMapper;

    public ImageScanResponseDTO toScanResponse(Scan scan) {
        ImageScanResponseDTO dto = modelMapper.map(scan, ImageScanResponseDTO.class);
        if (scan.getSource() != null) {
            dto.setSource(scan.getSource().name());
        }
        if (scan.getScanStatus() != null) {
            dto.setScanStatus(scan.getScanStatus().name());
        }

        if (scan.getDetectedObjects() != null) {
            dto.setDetectedObjects(scan.getDetectedObjects().stream()
                    .map(this::toDetectedObjectDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setDetectedObjects(Collections.emptyList());
        }
        return dto;
    }

    public DetectedObjectDTO toDetectedObjectDTO(DetectedObject obj) {
        return modelMapper.map(obj, DetectedObjectDTO.class);
    }

    public PronunciationResultResponseDTO toPronunciationResponse(PronunciationSession session) {
        PronunciationResultResponseDTO dto = modelMapper.map(session, PronunciationResultResponseDTO.class);
        if (session.getSessionType() != null) {
            dto.setSessionType(session.getSessionType().name());
        }
        return dto;
    }

    public RoleplayScenarioResponseDTO toRoleplayScenarioResponse(RoleplayScenario scenario) {
        return modelMapper.map(scenario, RoleplayScenarioResponseDTO.class);
    }

    public RoleplayChatResponseDTO toRoleplayChatResponse(RoleplaySession session, String aiMessage) {
        RoleplayChatResponseDTO dto = modelMapper.map(session, RoleplayChatResponseDTO.class);
        if (session.getScenario() != null) {
            dto.setScenarioId(session.getScenario().getId());
            dto.setAiPersona(session.getScenario().getAiPersona());
        }
        dto.setAiResponseText(aiMessage);
        return dto;
    }
}
