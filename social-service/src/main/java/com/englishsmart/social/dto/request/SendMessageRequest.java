package com.englishsmart.social.dto.request;

import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.enums.MessageType;
import lombok.Data;

@Data
public class SendMessageRequest {
    private Long senderId;
    private String senderName;
    private String senderAvatar;
    private MessageType type;
    private String content;
    private String attachmentUrl;
    private String attachmentName;
    private String attachmentSize;
    private ChatMessage.SharedPostInfo sharedPost;
    private ChatMessage.ReplyToInfo replyTo;
}
