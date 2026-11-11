package com.englishsmart.social.config;

import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
import com.englishsmart.social.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtIdentityService identityService;
    private final ChatService chatService;
    private final com.englishsmart.social.service.PresenceService presenceService;

    public WebSocketConfig(
            JwtIdentityService identityService,
            @org.springframework.context.annotation.Lazy ChatService chatService,
            @org.springframework.context.annotation.Lazy com.englishsmart.social.service.PresenceService presenceService
    ) {
        this.identityService = identityService;
        this.chatService = chatService;
        this.presenceService = presenceService;
    }

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,http://localhost:19006,https://smartenglish-admin.vercel.app,https://smartenglish-teacher.vercel.app}")
    private String allowedOrigins;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Destination prefixes for outgoing messages to subscribers
        config.enableSimpleBroker("/topic", "/queue");
        // Destination prefix for incoming messages from clients
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Register the "/ws-chat" endpoint, enabling SockJS fallback options
        registry.addEndpoint("/ws-chat")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        // Direct raw websocket endpoint as well
        registry.addEndpoint("/ws-chat-raw")
                .setAllowedOriginPatterns("*");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    throw new IllegalArgumentException("STOMP frame không hợp lệ");
                }
                if (SimpMessageType.CONNECT.equals(accessor.getMessageType())) {
                    String authorization = accessor.getFirstNativeHeader("Authorization");
                    if (authorization == null || authorization.isBlank()) {
                        authorization = accessor.getFirstNativeHeader("token");
                    }
                    if (authorization == null || authorization.isBlank()) {
                        authorization = accessor.getPasscode();
                    }
                    AuthenticatedUser actor = identityService.requireUser(authorization);
                    accessor.setUser(() -> actor.id().toString());
                    if (accessor.getSessionAttributes() != null) {
                        accessor.getSessionAttributes().put("userId", actor.id());
                    }
                    try {
                        presenceService.heartbeat(actor.id());
                    } catch (Exception ignored) {}
                } else if (SimpMessageType.DISCONNECT.equals(accessor.getMessageType())) {
                    // Do not immediately force offline on transient socket drop; Redis TTL handles graceful expiration
                } else if (SimpMessageType.SUBSCRIBE.equals(accessor.getMessageType())) {
                    Long userId = authenticatedUserId(accessor);
                    if (userId == null) {
                        throw new SecurityException("Yêu cầu xác thực tài khoản để đăng ký lắng nghe sự kiện WebSocket");
                    }
                    authorizeSubscription(accessor.getDestination(), userId);
                } else if (SimpMessageType.MESSAGE.equals(accessor.getMessageType())) {
                    Long userId = authenticatedUserId(accessor);
                    if (userId == null) {
                        throw new SecurityException("Yêu cầu xác thực tài khoản khi gửi tin nhắn WebSocket");
                    }
                    String destination = accessor.getDestination();
                    if (destination == null || !destination.startsWith("/app/")) {
                        throw new IllegalArgumentException("Client không được phát trực tiếp vào broker topic");
                    }
                }
                return message;
            }
        });
    }

    private Long authenticatedUserId(StompHeaderAccessor accessor) {
        if (accessor.getUser() != null) {
            try {
                return Long.valueOf(accessor.getUser().getName());
            } catch (Exception ignored) {}
        }
        if (accessor.getSessionAttributes() != null && accessor.getSessionAttributes().get("userId") != null) {
            try {
                return Long.valueOf(accessor.getSessionAttributes().get("userId").toString());
            } catch (Exception ignored) {}
        }
        String authorization = accessor.getFirstNativeHeader("Authorization");
        if (authorization != null && !authorization.isBlank()) {
            try {
                return identityService.requireUser(authorization).id();
            } catch (Exception ignored) {}
        }
        return null;
    }

    private void authorizeSubscription(String destination, Long userId) {
        if (destination == null || userId == null) return;
        if (destination.startsWith("/topic/conversation/")) {
            String sub = destination.substring("/topic/conversation/".length());
            String conversationId = sub.split("/")[0];
            if ("6aa25b62dedd11425c017e6a".equals(conversationId)) {
                try {
                    chatService.ensureUserInDefaultGroup(userId);
                } catch (Exception ignored) {}
            }
            try {
                ChatConversation conversation = chatService.getConversationById(conversationId);
                if (conversation.getMemberIds() == null || !conversation.getMemberIds().contains(userId)) {
                    throw new SecurityException("Bạn không phải thành viên của cuộc trò chuyện này");
                }
            } catch (SecurityException se) {
                throw se;
            } catch (Exception e) {
                throw new SecurityException("Không thể xác thực quyền truy cập cuộc trò chuyện: " + e.getMessage());
            }
        } else if (destination.startsWith("/topic/user/")) {
            String targetUserIdStr = destination.substring("/topic/user/".length()).split("/")[0];
            try {
                Long targetUserId = Long.valueOf(targetUserIdStr);
                if (!targetUserId.equals(userId)) {
                    throw new SecurityException("Không được phép đăng ký lắng nghe sự kiện của người dùng khác");
                }
            } catch (NumberFormatException e) {
                throw new SecurityException("Đích đến user topic không hợp lệ");
            }
        }
    }
}
