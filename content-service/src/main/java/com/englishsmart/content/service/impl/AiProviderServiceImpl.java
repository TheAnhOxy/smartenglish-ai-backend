package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.AiKeyConfigRequest;
import com.englishsmart.content.dto.request.AiSystemConfigRequest;
import com.englishsmart.content.dto.response.AiKeyConfigDTO;
import com.englishsmart.content.dto.response.AiSystemConfigDTO;
import com.englishsmart.content.dto.response.AiTestConnectionResponse;
import com.englishsmart.content.exception.InvalidDataException;
import com.englishsmart.content.service.AiProviderService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiProviderServiceImpl implements AiProviderService {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${gemini.api-key:}")
    private String geminiApiKeysEnv;

    @Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String geminiUrl;

    @Value("${gemini.models:${gemini.model:gemini-2.5-flash,gemini-1.5-flash}}")
    private String geminiModelsConfig;

    // In-memory runtime state for dynamic AI configuration
    private String activeProvider = "gemini";
    private String primaryModel = "gemini-2.5-flash";
    private String fallbackModel = "gemini-1.5-flash";
    private double temperature = 0.4;
    private int maxOutputTokens = 2048;
    private boolean autoFallbackEnabled = true;

    // Raw internal key record (stored in memory)
    private static class InternalKeyRecord {
        String id;
        String provider; // "gemini", "groq", "openrouter", "openai"
        String label;
        String rawKey;
        String model;
        boolean isActive;
        boolean isFallback;
        int dailyUsage;
        int quotaLimit;
        Long lastLatencyMs;
        String lastCall;
    }

    private final List<InternalKeyRecord> keyPool = new CopyOnWriteArrayList<>();

    @PostConstruct
    public void init() {
        // Khởi tạo từ biến môi trường nếu có
        if (geminiApiKeysEnv != null && !geminiApiKeysEnv.isBlank()) {
            String[] keys = geminiApiKeysEnv.split(",");
            int idx = 1;
            for (String k : keys) {
                String clean = k.trim();
                if (!clean.isBlank()) {
                    InternalKeyRecord rec = new InternalKeyRecord();
                    rec.id = "gemini-env-" + idx;
                    rec.provider = "gemini";
                    rec.label = "Gemini Key #" + idx + " (Biến môi trường)";
                    rec.rawKey = clean;
                    rec.model = "gemini-2.5-flash";
                    rec.isActive = (idx == 1);
                    rec.isFallback = true;
                    rec.dailyUsage = 0;
                    rec.quotaLimit = 50000;
                    keyPool.add(rec);
                    idx++;
                }
            }
            log.info("🤖 [AiProviderService] Đã tải {} Google Gemini keys từ biến môi trường", keyPool.size());
        }
    }

    @Override
    public synchronized AiSystemConfigDTO getConfig() {
        return AiSystemConfigDTO.builder()
                .activeProvider(activeProvider)
                .primaryModel(primaryModel)
                .fallbackModel(fallbackModel)
                .temperature(temperature)
                .maxOutputTokens(maxOutputTokens)
                .autoFallbackEnabled(autoFallbackEnabled)
                .keys(keyPool.stream().map(this::toDTO).toList())
                .build();
    }

    @Override
    public synchronized AiSystemConfigDTO updateConfig(AiSystemConfigRequest request) {
        if (request == null) return getConfig();

        if (request.getActiveProvider() != null && !request.getActiveProvider().isBlank()) {
            this.activeProvider = request.getActiveProvider().trim().toLowerCase();
        }
        if (request.getPrimaryModel() != null && !request.getPrimaryModel().isBlank()) {
            this.primaryModel = request.getPrimaryModel().trim();
        }
        if (request.getFallbackModel() != null && !request.getFallbackModel().isBlank()) {
            this.fallbackModel = request.getFallbackModel().trim();
        }
        if (request.getTemperature() != null) {
            this.temperature = Math.max(0.0, Math.min(1.0, request.getTemperature()));
        }
        if (request.getMaxOutputTokens() != null) {
            this.maxOutputTokens = Math.max(256, Math.min(8192, request.getMaxOutputTokens()));
        }
        if (request.getAutoFallbackEnabled() != null) {
            this.autoFallbackEnabled = request.getAutoFallbackEnabled();
        }

        if (request.getKeys() != null) {
            for (AiKeyConfigRequest k : request.getKeys()) {
                addOrUpdateKey(k);
            }
        }

        log.info("⚙️ [AiProviderService] Đã cập nhật cấu hình AI: activeProvider='{}', primaryModel='{}', temp={}",
                activeProvider, primaryModel, temperature);

        return getConfig();
    }

    @Override
    public synchronized AiKeyConfigDTO addOrUpdateKey(AiKeyConfigRequest req) {
        if (req == null) throw new InvalidDataException("Dữ liệu cấu hình khóa không hợp lệ");
        if (req.getProvider() == null || req.getProvider().isBlank()) {
            throw new InvalidDataException("Vui lòng chọn nhà cung cấp AI (Google Gemini, Groq, OpenRouter...)");
        }
        if (req.getLabel() == null || req.getLabel().isBlank()) {
            throw new InvalidDataException("Vui lòng đặt tên gợi nhớ cho khóa");
        }

        String normProvider = req.getProvider().trim().toLowerCase();

        // Tìm khóa hiện tại nếu có id
        InternalKeyRecord record = null;
        if (req.getId() != null && !req.getId().isBlank()) {
            record = keyPool.stream().filter(k -> k.id.equals(req.getId())).findFirst().orElse(null);
        }

        if (record == null) {
            if (req.getApiKey() == null || req.getApiKey().isBlank()) {
                throw new InvalidDataException("Vui lòng nhập mã API Key");
            }
            record = new InternalKeyRecord();
            record.id = normProvider + "-" + UUID.randomUUID().toString().substring(0, 8);
            record.dailyUsage = 0;
            keyPool.add(record);
        }

        record.provider = normProvider;
        record.label = req.getLabel().trim();

        if (req.getApiKey() != null && !req.getApiKey().isBlank()) {
            record.rawKey = req.getApiKey().trim();
        }

        if (req.getModel() != null && !req.getModel().isBlank()) {
            record.model = req.getModel().trim();
        } else {
            record.model = defaultModelForProvider(normProvider);
        }

        if (req.getIsActive() != null && req.getIsActive()) {
            for (InternalKeyRecord k : keyPool) {
                k.isActive = false;
            }
            record.isActive = true;
            this.activeProvider = normProvider;
            this.primaryModel = record.model;
        }

        if (req.getIsFallback() != null) {
            record.isFallback = req.getIsFallback();
        }
        if (req.getQuotaLimit() != null && req.getQuotaLimit() > 0) {
            record.quotaLimit = req.getQuotaLimit();
        } else if (record.quotaLimit <= 0) {
            record.quotaLimit = 50000;
        }

        log.info("🔑 [AiProviderService] Đã lưu khóa: id='{}', provider='{}', label='{}'",
                record.id, record.provider, record.label);

        return toDTO(record);
    }

    @Override
    public synchronized void deleteKey(String keyId) {
        if (keyId == null || keyId.isBlank()) return;
        boolean removed = keyPool.removeIf(k -> k.id.equals(keyId));
        if (removed) {
            log.info("🗑️ [AiProviderService] Đã xóa khóa AI id='{}'", keyId);
            // Nếu xóa mất active key, gán key đầu tiên làm active nếu còn
            if (keyPool.stream().noneMatch(k -> k.isActive) && !keyPool.isEmpty()) {
                keyPool.get(0).isActive = true;
                this.activeProvider = keyPool.get(0).provider;
                this.primaryModel = keyPool.get(0).model;
            }
        }
    }

    @Override
    public synchronized AiKeyConfigDTO activateKey(String keyId) {
        InternalKeyRecord target = keyPool.stream()
                .filter(k -> k.id.equals(keyId))
                .findFirst()
                .orElseThrow(() -> new InvalidDataException("Không tìm thấy khóa AI với ID: " + keyId));

        for (InternalKeyRecord k : keyPool) {
            k.isActive = false;
        }
        target.isActive = true;
        this.activeProvider = target.provider;
        this.primaryModel = target.model;

        log.info("⭐ [AiProviderService] Đã kích hoạt khóa chính: id='{}', provider='{}', model='{}'",
                target.id, target.provider, target.model);

        return toDTO(target);
    }

    @Override
    public AiTestConnectionResponse testConnection(String provider, String apiKey, String model) {
        String effProvider = (provider != null && !provider.isBlank()) ? provider.trim().toLowerCase() : this.activeProvider;
        String effKey = (apiKey != null && !apiKey.isBlank()) ? apiKey.trim() : getActiveKeyForProvider(effProvider);
        String effModel = (model != null && !model.isBlank()) ? model.trim() : defaultModelForProvider(effProvider);

        if (effKey == null || effKey.isBlank()) {
            return AiTestConnectionResponse.builder()
                    .success(false)
                    .provider(effProvider)
                    .model(effModel)
                    .latencyMs(0L)
                    .message("Chưa cấu hình API Key cho nhà cung cấp này.")
                    .build();
        }

        long start = System.currentTimeMillis();
        try {
            if ("groq".equals(effProvider)) {
                callOpenAiCompatibleApi("https://api.groq.com/openai/v1/chat/completions",
                        effKey, effModel, "Say OK", "You are a health checker. Reply with only 'OK'.", false, 0.1, 10);
            } else if ("openrouter".equals(effProvider)) {
                callOpenAiCompatibleApi("https://openrouter.ai/api/v1/chat/completions",
                        effKey, effModel, "Say OK", "You are a health checker. Reply with only 'OK'.", false, 0.1, 10);
            } else if ("openai".equals(effProvider)) {
                callOpenAiCompatibleApi("https://api.openai.com/v1/chat/completions",
                        effKey, effModel, "Say OK", "You are a health checker. Reply with only 'OK'.", false, 0.1, 10);
            } else {
                // Gemini
                callGeminiDirect(effKey, effModel, "Reply with 'OK'", null, false, 0.1, 10);
            }
            long latency = System.currentTimeMillis() - start;

            // Cập nhật thống kê latency cho key nếu tìm thấy
            keyPool.stream().filter(k -> k.provider.equalsIgnoreCase(effProvider)).findFirst().ifPresent(k -> {
                k.lastLatencyMs = latency;
                k.lastCall = "Vừa xong";
            });

            return AiTestConnectionResponse.builder()
                    .success(true)
                    .provider(effProvider)
                    .model(effModel)
                    .latencyMs(latency)
                    .message("Kết nối thành công tới " + effProvider.toUpperCase() + " (" + effModel + ")")
                    .build();
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            log.warn("❌ Lỗi kiểm tra kết nối AI provider '{}': {}", effProvider, e.getMessage());
            return AiTestConnectionResponse.builder()
                    .success(false)
                    .provider(effProvider)
                    .model(effModel)
                    .latencyMs(latency)
                    .message("Lỗi kết nối: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public String callChatCompletion(String prompt, String systemInstruction, Double temp, Integer maxTokens, boolean jsonMode) {
        double effTemp = temp != null ? temp : this.temperature;
        int effTokens = maxTokens != null ? maxTokens : this.maxOutputTokens;

        List<InternalKeyRecord> candidates = new ArrayList<>();
        // 1. Ưu tiên khóa active của activeProvider
        keyPool.stream().filter(k -> k.isActive).findFirst().ifPresent(candidates::add);
        // 2. Tiếp theo là các khóa cùng provider
        keyPool.stream().filter(k -> !k.isActive && k.provider.equalsIgnoreCase(this.activeProvider)).forEach(candidates::add);
        // 3. Nếu bật fallback, đưa các khóa của provider khác vào
        if (autoFallbackEnabled) {
            keyPool.stream().filter(k -> !k.provider.equalsIgnoreCase(this.activeProvider)).forEach(candidates::add);
        }

        Exception lastEx = null;

        for (InternalKeyRecord rec : candidates) {
            long t0 = System.currentTimeMillis();
            try {
                String reply = null;
                if ("groq".equalsIgnoreCase(rec.provider)) {
                    reply = callOpenAiCompatibleApi("https://api.groq.com/openai/v1/chat/completions",
                            rec.rawKey, rec.model != null ? rec.model : "llama-3.3-70b-versatile",
                            prompt, systemInstruction, jsonMode, effTemp, effTokens);
                } else if ("openrouter".equalsIgnoreCase(rec.provider)) {
                    reply = callOpenAiCompatibleApi("https://openrouter.ai/api/v1/chat/completions",
                            rec.rawKey, rec.model != null ? rec.model : "deepseek/deepseek-chat",
                            prompt, systemInstruction, jsonMode, effTemp, effTokens);
                } else if ("openai".equalsIgnoreCase(rec.provider)) {
                    reply = callOpenAiCompatibleApi("https://api.openai.com/v1/chat/completions",
                            rec.rawKey, rec.model != null ? rec.model : "gpt-4o-mini",
                            prompt, systemInstruction, jsonMode, effTemp, effTokens);
                } else {
                    reply = callGeminiDirect(rec.rawKey, rec.model != null ? rec.model : "gemini-2.5-flash",
                            prompt, systemInstruction, jsonMode, effTemp, effTokens);
                }

                if (reply != null && !reply.isBlank()) {
                    rec.dailyUsage++;
                    rec.lastLatencyMs = System.currentTimeMillis() - t0;
                    rec.lastCall = "Vừa xong";
                    log.info("✨ [AiProvider] Gọi thành công qua provider='{}', model='{}' ({} ms)",
                            rec.provider, rec.model, rec.lastLatencyMs);
                    return reply;
                }
            } catch (Exception e) {
                lastEx = e;
                log.warn("⚠️ [AiProvider] Khóa '{}' ({}) gặp sự cố: {}. Chuyển sang khóa dự phòng...",
                        rec.label, rec.provider, e.getMessage());
            }
        }

        if (lastEx != null) {
            log.error("❌ Toàn bộ các khóa AI trong hệ thống đều gặp sự cố: {}", lastEx.getMessage());
            throw new RuntimeException("Lỗi kết nối AI: " + lastEx.getMessage(), lastEx);
        }

        throw new RuntimeException("Chưa cấu hình bất kỳ khóa AI nào trong hệ thống.");
    }

    @Override
    public synchronized String getPrimaryModel() {
        return (primaryModel != null && !primaryModel.isBlank()) ? primaryModel : "gemini-2.5-flash";
    }

    @Override
    public synchronized List<String> getRawApiKeysForProvider(String provider) {
        String p = provider != null ? provider.trim().toLowerCase() : "gemini";
        List<String> rawKeys = new ArrayList<>();
        // 1. Khóa đang active của provider
        keyPool.stream()
                .filter(k -> k.provider.equalsIgnoreCase(p) && k.isActive && k.rawKey != null && !k.rawKey.isBlank())
                .map(k -> k.rawKey.trim())
                .forEach(rawKeys::add);
        // 2. Các khóa còn lại của provider
        keyPool.stream()
                .filter(k -> k.provider.equalsIgnoreCase(p) && !k.isActive && k.rawKey != null && !k.rawKey.isBlank())
                .map(k -> k.rawKey.trim())
                .filter(k -> !rawKeys.contains(k))
                .forEach(rawKeys::add);
        return rawKeys;
    }

    private String callOpenAiCompatibleApi(String endpoint, String apiKey, String model,
                                          String prompt, String systemInstruction,
                                          boolean jsonMode, double temp, int maxTokens) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        headers.set("User-Agent", "SmartEnglish-AI-Gateway/1.0");

        List<Map<String, String>> messages = new ArrayList<>();
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemInstruction));
        }
        messages.add(Map.of("role", "user", "content", prompt));

        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", temp);
        body.put("max_tokens", maxTokens);

        if (jsonMode) {
            body.put("response_format", Map.of("type", "json_object"));
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode choices = root.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                return choices.get(0).path("message").path("content").asText("");
            }
        }
        throw new RuntimeException("API phản hồi mã " + response.getStatusCode());
    }

    private String callGeminiDirect(String apiKey, String model, String prompt,
                                   String systemInstruction, boolean jsonMode,
                                   double temp, int maxTokens) throws Exception {
        String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, model, apiKey);

        Map<String, Object> textPart = Map.of("text", prompt);
        Map<String, Object> contents = Map.of("parts", List.of(textPart));

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("temperature", temp);
        generationConfig.put("maxOutputTokens", maxTokens);
        if (jsonMode) {
            generationConfig.put("responseMimeType", "application/json");
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", List.of(contents));
        requestBody.put("generationConfig", generationConfig);

        if (systemInstruction != null && !systemInstruction.isBlank()) {
            requestBody.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && !candidates.isEmpty()) {
                return candidates.get(0).path("content").path("parts").get(0).path("text").asText("");
            }
        }
        throw new RuntimeException("Gemini phản hồi mã " + response.getStatusCode());
    }

    private String getActiveKeyForProvider(String provider) {
        return keyPool.stream()
                .filter(k -> k.provider.equalsIgnoreCase(provider))
                .map(k -> k.rawKey)
                .findFirst()
                .orElse("");
    }

    private String defaultModelForProvider(String provider) {
        if ("groq".equalsIgnoreCase(provider)) return "llama-3.3-70b-versatile";
        if ("openrouter".equalsIgnoreCase(provider)) return "deepseek/deepseek-chat";
        if ("openai".equalsIgnoreCase(provider)) return "gpt-4o-mini";
        return "gemini-2.5-flash";
    }

    private AiKeyConfigDTO toDTO(InternalKeyRecord rec) {
        String masked = rec.rawKey != null && rec.rawKey.length() > 8
                ? rec.rawKey.substring(0, 4) + "••••••••" + rec.rawKey.substring(rec.rawKey.length() - 4)
                : "••••••••";

        return AiKeyConfigDTO.builder()
                .id(rec.id)
                .provider(rec.provider)
                .label(rec.label)
                .keyMasked(masked)
                .model(rec.model)
                .isActive(rec.isActive)
                .isFallback(rec.isFallback)
                .status(rec.isActive ? "ACTIVE" : "STANDBY")
                .dailyUsage(rec.dailyUsage)
                .quotaLimit(rec.quotaLimit)
                .lastLatencyMs(rec.lastLatencyMs)
                .lastCall(rec.lastCall != null ? rec.lastCall : "Chưa gọi")
                .build();
    }
}
