package com.englishsmart.social.config;

import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
import com.englishsmart.social.service.ChatService;
import com.englishsmart.social.service.PresenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebSocketSecurityTest {

    @Mock
    private JwtIdentityService identityService;

    @Mock
    private ChatService chatService;

    @Mock
    private PresenceService presenceService;

    @Mock
    private ChannelRegistration channelRegistration;

    @Mock
    private MessageChannel messageChannel;

    private ChannelInterceptor interceptor;

    private final AuthenticatedUser studentUser = new AuthenticatedUser(100L, "STUDENT", "Student A");

    @BeforeEach
    void setUp() {
        WebSocketConfig webSocketConfig = new WebSocketConfig(identityService, chatService, presenceService);
        ArgumentCaptor<ChannelInterceptor> captor = ArgumentCaptor.forClass(ChannelInterceptor.class);
        doAnswer(invocation -> null).when(channelRegistration).interceptors(captor.capture());

        webSocketConfig.configureClientInboundChannel(channelRegistration);
        interceptor = captor.getValue();
        assertNotNull(interceptor, "ChannelInterceptor must be registered");
    }

    @Test
    @DisplayName("CONNECT frame with missing token throws 401 Unauthorized ResponseStatusException")
    void testConnect_missingToken_throwsException() {
        when(identityService.requireUser(null))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing JWT token"));

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(ResponseStatusException.class, () -> interceptor.preSend(message, messageChannel));
    }

    @Test
    @DisplayName("CONNECT frame with valid token binds Principal and session attributes")
    void testConnect_validToken_bindsPrincipal() {
        when(identityService.requireUser("Bearer valid-token")).thenReturn(studentUser);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        accessor.addNativeHeader("Authorization", "Bearer valid-token");
        accessor.setSessionAttributes(new HashMap<>());
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, messageChannel);
        assertNotNull(result);

        assertNotNull(accessor.getUser());
        assertEquals("100", accessor.getUser().getName());
        assertEquals(100L, accessor.getSessionAttributes().get("userId"));
        verify(presenceService).heartbeat(100L);
    }

    @Test
    @DisplayName("SUBSCRIBE to conversation by non-member throws SecurityException")
    void testSubscribe_conversationByNonMember_throwsSecurityException() {
        ChatConversation conv = ChatConversation.builder()
                .id("conv-1")
                .memberIds(List.of(200L, 300L)) // 100L is not a member
                .build();
        when(chatService.getConversationById("conv-1")).thenReturn(conv);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/conversation/conv-1");
        accessor.setUser(() -> "100");
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        SecurityException ex = assertThrows(SecurityException.class, () -> interceptor.preSend(message, messageChannel));
        assertTrue(ex.getMessage().contains("không phải thành viên"));
    }

    @Test
    @DisplayName("SUBSCRIBE to conversation by member succeeds")
    void testSubscribe_conversationByMember_succeeds() {
        ChatConversation conv = ChatConversation.builder()
                .id("conv-1")
                .memberIds(List.of(100L, 200L)) // 100L is a member
                .build();
        when(chatService.getConversationById("conv-1")).thenReturn(conv);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/conversation/conv-1");
        accessor.setUser(() -> "100");
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, messageChannel);
        assertNotNull(result);
    }

    @Test
    @DisplayName("SUBSCRIBE to another user's private topic throws SecurityException")
    void testSubscribe_otherUserTopic_throwsSecurityException() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/user/999"); // Trying to spy on user 999
        accessor.setUser(() -> "100"); // Authenticated as 100
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        SecurityException ex = assertThrows(SecurityException.class, () -> interceptor.preSend(message, messageChannel));
        assertTrue(ex.getMessage().contains("Không được phép"));
    }

    @Test
    @DisplayName("SUBSCRIBE to own private topic succeeds")
    void testSubscribe_ownUserTopic_succeeds() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/user/100");
        accessor.setUser(() -> "100");
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, messageChannel);
        assertNotNull(result);
    }

    @Test
    @DisplayName("MESSAGE frame without /app/ prefix throws IllegalArgumentException")
    void testMessage_withoutAppPrefix_throwsIllegalArgumentException() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setDestination("/topic/conversation/conv-1"); // Direct broker publish
        accessor.setUser(() -> "100");
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(message, messageChannel));
    }
}
