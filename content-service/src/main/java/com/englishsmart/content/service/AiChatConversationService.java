package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.*;
import com.englishsmart.content.entity.AiChatConversation;
import com.englishsmart.content.entity.AiChatMessage;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.AiChatConversationRepository;
import com.englishsmart.content.repository.AiChatMessageRepository;
import com.englishsmart.content.security.AiChatIdentity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AiChatConversationService {
    private final AiChatConversationRepository conversationRepository;
    private final AiChatMessageRepository messageRepository;
    private final GeminiAiService geminiAiService;
    private final AiChatQuotaService quotaService;

    @Transactional
    public AiChatConversationDTO createConversation(AiChatIdentity identity) {
        AiChatConversation saved = conversationRepository.save(AiChatConversation.builder()
                .userId(identity.userId())
                .userRole(identity.role())
                .title("Cuộc trò chuyện mới")
                .archived(false)
                .build());
        return toConversationDto(saved);
    }

    @Transactional(readOnly = true)
    public AiChatPageDTO<AiChatConversationDTO> listConversations(AiChatIdentity identity, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<AiChatConversation> result = conversationRepository
                .findByUserIdAndArchivedFalseOrderByLastMessageAtDesc(identity.userId(), PageRequest.of(Math.max(page, 0), safeSize));
        return AiChatPageDTO.<AiChatConversationDTO>builder()
                .items(result.getContent().stream().map(this::toConversationDto).toList())
                .page(result.getNumber()).size(result.getSize())
                .totalElements(result.getTotalElements()).totalPages(result.getTotalPages())
                .hasMore(result.hasNext()).build();
    }

    @Transactional(readOnly = true)
    public AiChatPageDTO<AiChatMessageDTO> listMessages(AiChatIdentity identity, Long conversationId, int page, int size) {
        requireOwnedConversation(identity, conversationId);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AiChatMessage> result = messageRepository.findByConversation_IdOrderByCreatedAtDescIdDesc(
                conversationId, PageRequest.of(Math.max(page, 0), safeSize));
        List<AiChatMessageDTO> chronological = new ArrayList<>(result.getContent().stream().map(this::toMessageDto).toList());
        Collections.reverse(chronological);
        return AiChatPageDTO.<AiChatMessageDTO>builder()
                .items(chronological).page(result.getNumber()).size(result.getSize())
                .totalElements(result.getTotalElements()).totalPages(result.getTotalPages())
                .hasMore(result.hasNext()).build();
    }

    public AiChatReplyDTO sendMessage(AiChatIdentity identity, Long conversationId, String content) {
        AiChatConversation conversation = requireOwnedConversation(identity, conversationId);
        AiChatMessage userMessage = messageRepository.save(AiChatMessage.builder()
                .conversation(conversation).role("USER").content(content.trim()).status("COMPLETED").build());

        AiChatQuotaDTO quota = null;
        OffsetDateTime startedAt = OffsetDateTime.now();
        try {
            quota = quotaService.reserve(identity);
            List<AiChatMessage> contextMessages = messageRepository
                    .findTop10ByConversation_IdOrderByCreatedAtDescIdDesc(conversationId);
            Collections.reverse(contextMessages);
            List<Map<String, Object>> context = contextMessages.stream()
                    .map(message -> Map.<String, Object>of(
                            "role", "USER".equals(message.getRole()) ? "user" : "model",
                            "content", message.getContent()))
                    .toList();

            String reply = geminiAiService.chat(context, identity.role());
            AiChatMessage assistant = messageRepository.save(AiChatMessage.builder()
                    .conversation(conversation).role("ASSISTANT").content(reply).status("COMPLETED")
                    .latencyMs(Duration.between(startedAt, OffsetDateTime.now()).toMillis()).build());

            if ("Cuộc trò chuyện mới".equals(conversation.getTitle())) {
                conversation.setTitle(content.trim().length() > 80 ? content.trim().substring(0, 80) + "…" : content.trim());
            }
            conversation.setLastMessageAt(assistant.getCreatedAt());
            conversationRepository.save(conversation);
            return AiChatReplyDTO.builder().conversation(toConversationDto(conversation))
                    .userMessage(toMessageDto(userMessage)).assistantMessage(toMessageDto(assistant)).quota(quota).build();
        } catch (RuntimeException e) {
            if (quota != null) quotaService.release(identity);
            userMessage.setStatus("FAILED");
            messageRepository.save(userMessage);
            throw e;
        }
    }

    @Transactional
    public void archiveConversation(AiChatIdentity identity, Long conversationId) {
        AiChatConversation conversation = requireOwnedConversation(identity, conversationId);
        conversation.setArchived(true);
        conversationRepository.save(conversation);
    }

    public AiChatQuotaDTO getQuota(AiChatIdentity identity) {
        return quotaService.current(identity);
    }

    private AiChatConversation requireOwnedConversation(AiChatIdentity identity, Long conversationId) {
        return conversationRepository.findByIdAndUserId(conversationId, identity.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cuộc trò chuyện"));
    }

    private AiChatConversationDTO toConversationDto(AiChatConversation entity) {
        return AiChatConversationDTO.builder().id(entity.getId()).title(entity.getTitle())
                .summary(entity.getSummary()).lastMessageAt(entity.getLastMessageAt())
                .createdAt(entity.getCreatedAt()).build();
    }

    private AiChatMessageDTO toMessageDto(AiChatMessage entity) {
        return AiChatMessageDTO.builder().id(entity.getId()).role(entity.getRole().toLowerCase())
                .content(entity.getContent()).status(entity.getStatus()).createdAt(entity.getCreatedAt()).build();
    }
}
