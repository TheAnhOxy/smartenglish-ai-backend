package com.englishsmart.social.dto.request;

import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.enums.MessageType;
import lombok.Data;
import jakarta.validation.constraints.Size;

@Data
public class SendMessageRequest {
    private Long senderId;
    private String senderName;
    @Size(max = 2048)
    private String senderAvatar;
    private MessageType type;
    @Size(max = 4000)
    private String content;
    @Size(max = 2048)
    private String attachmentUrl;
    @Size(max = 255)
    private String attachmentName;
    @Size(max = 64)
    private String attachmentSize;
    private ChatMessage.SharedPostInfo sharedPost;
    private ChatMessage.ReplyToInfo replyTo;
}
