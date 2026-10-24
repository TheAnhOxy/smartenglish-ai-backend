package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.AiKeyConfigRequest;
import com.englishsmart.content.dto.request.AiSystemConfigRequest;
import com.englishsmart.content.dto.response.AiKeyConfigDTO;
import com.englishsmart.content.dto.response.AiSystemConfigDTO;
import com.englishsmart.content.dto.response.AiTestConnectionResponse;

public interface AiProviderService {
    AiSystemConfigDTO getConfig();
    AiSystemConfigDTO updateConfig(AiSystemConfigRequest request);
    AiKeyConfigDTO addOrUpdateKey(AiKeyConfigRequest request);
    void deleteKey(String keyId);
    AiKeyConfigDTO activateKey(String keyId);
    AiTestConnectionResponse testConnection(String provider, String apiKey, String model);
    String callChatCompletion(String prompt, String systemInstruction, Double temperature, Integer maxTokens, boolean jsonMode);
    String getPrimaryModel();
    java.util.List<String> getRawApiKeysForProvider(String provider);
}
