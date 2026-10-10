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

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,http://localhost:19006}")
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
                    if (userId != null) {
                        authorizeSubscription(accessor.getDestination(), userId);
                    }
                } else if (SimpMessageType.MESSAGE.equals(accessor.getMessageType())) {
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
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                return identityService.requireUser(authorization).id();
            } catch (Exception ignored) {}
        }
        return null;
    }

    private void authorizeSubscription(String destination, Long userId) {
        if (destination == null || userId == null) return;
        if (destination.startsWith("/topic/conversation/")) {
            String conversationId = destination.substring("/topic/conversation/".length()).split("/")[0];
            if ("6aa25b62dedd11425c017e6a".equals(conversationId)) {
                try {
                    chatService.ensureUserInDefaultGroup(userId);
                } catch (Exception ignored) {}
            }
        }
    }
}
