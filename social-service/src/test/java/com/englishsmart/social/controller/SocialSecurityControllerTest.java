package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.CreatePostRequest;
import com.englishsmart.social.dto.request.FriendRequestDto;
import com.englishsmart.social.dto.request.SendMessageRequest;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.entity.CommunityPost;
import com.englishsmart.social.enums.ConversationType;
import com.englishsmart.social.exception.ForBiddenException;
import com.englishsmart.social.exception.GlobalExceptionHandling;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
import com.englishsmart.social.service.ChatService;
import com.englishsmart.social.service.FriendshipService;
import com.englishsmart.social.service.PostService;
import com.englishsmart.social.service.ReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class SocialSecurityControllerTest {

    private MockMvc mockMvcChat;
    private MockMvc mockMvcPost;
    private MockMvc mockMvcFriend;
    private MockMvc mockMvcAdminReport;

    @Mock
    private ChatService chatService;

    @Mock
    private PostService postService;

    @Mock
    private FriendshipService friendshipService;

    @Mock
    private ReportService reportService;

    @Mock
    private JwtIdentityService identityService;

    @InjectMocks
    private ChatController chatController;

    @InjectMocks
    private PostController postController;

    @InjectMocks
    private FriendController friendController;

    @InjectMocks
    private AdminReportController adminReportController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final AuthenticatedUser studentUser = new AuthenticatedUser(100L, "STUDENT", "Student A");
    private final AuthenticatedUser adminUser = new AuthenticatedUser(1L, "ADMIN", "Admin Boss");

    @BeforeEach
    void setUp() {
        GlobalExceptionHandling exceptionHandling = new GlobalExceptionHandling();
        mockMvcChat = MockMvcBuilders.standaloneSetup(chatController)
                .setControllerAdvice(exceptionHandling)
                .build();
        mockMvcPost = MockMvcBuilders.standaloneSetup(postController)
                .setControllerAdvice(exceptionHandling)
                .build();
        mockMvcFriend = MockMvcBuilders.standaloneSetup(friendController)
                .setControllerAdvice(exceptionHandling)
                .build();
        mockMvcAdminReport = MockMvcBuilders.standaloneSetup(adminReportController)
                .setControllerAdvice(exceptionHandling)
                .build();
    }

    @Test
    @DisplayName("Spoofed userId in query parameter is ignored; identity strictly resolved from JWT")
    void testChatController_spoofedUserIdInQuery_isIgnored() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);
        when(chatService.getUserConversations(100L)).thenReturn(Collections.emptyList());

        mockMvcChat.perform(get("/social/conversations")
                        .header("Authorization", "Bearer token-100")
                        .queryParam("userId", "9999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        verify(chatService).getUserConversations(100L);
        verify(chatService, never()).getUserConversations(9999L);
    }

    @Test
    @DisplayName("Non-member reading conversation messages returns 403 Forbidden")
    void testChatController_nonMemberReadingMessages_returns403() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        ChatConversation conv = ChatConversation.builder()
                .id("conv-1")
                .memberIds(List.of(200L, 300L)) // 100L is NOT a member
                .build();
        when(chatService.getConversationById("conv-1")).thenReturn(conv);

        mockMvcChat.perform(get("/social/conversations/conv-1/messages")
                        .header("Authorization", "Bearer token-100"))
                .andExpect(status().isForbidden());

        verify(chatService, never()).getMessages(anyString(), anyInt(), anyInt(), any());
    }

    @Test
    @DisplayName("Non-member sending message to conversation returns 403 Forbidden")
    void testChatController_nonMemberSendingMessage_returns403() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        ChatConversation conv = ChatConversation.builder()
                .id("conv-1")
                .memberIds(List.of(200L, 300L)) // 100L is NOT a member
                .build();
        when(chatService.getConversationById("conv-1")).thenReturn(conv);

        SendMessageRequest req = new SendMessageRequest();
        req.setContent("Hello world");

        mockMvcChat.perform(post("/social/conversations/conv-1/messages")
                        .header("Authorization", "Bearer token-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        verify(chatService, never()).sendMessage(anyString(), any());
    }

    @Test
    @DisplayName("Message recall by original sender is allowed")
    void testChatController_recallMessage_bySender_isAllowed() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        ChatConversation conv = ChatConversation.builder()
                .id("conv-1")
                .memberIds(List.of(100L, 200L))
                .build();
        when(chatService.getConversationById("conv-1")).thenReturn(conv);

        ChatMessage msg = ChatMessage.builder()
                .id("msg-1")
                .conversationId("conv-1")
                .senderId(100L) // studentUser is sender
                .content("Recalled")
                .build();
        when(chatService.recallMessage("conv-1", "msg-1", 100L)).thenReturn(msg);

        mockMvcChat.perform(post("/social/conversations/conv-1/messages/msg-1/recall")
                        .header("Authorization", "Bearer token-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        verify(chatService).recallMessage("conv-1", "msg-1", 100L);
    }

    @Test
    @DisplayName("Message recall by non-sender returns 403 Forbidden")
    void testChatController_recallMessage_byNonSender_returns403() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        ChatConversation conv = ChatConversation.builder()
                .id("conv-1")
                .memberIds(List.of(100L, 200L))
                .build();
        when(chatService.getConversationById("conv-1")).thenReturn(conv);

        when(chatService.recallMessage("conv-1", "msg-1", 100L))
                .thenThrow(new ForBiddenException("Chỉ người gửi mới có quyền thu hồi tin nhắn này"));

        mockMvcChat.perform(post("/social/conversations/conv-1/messages/msg-1/recall")
                        .header("Authorization", "Bearer token-100"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Regular member attempting to pin a message in group chat returns 403 Forbidden")
    void testChatController_pinMessageInGroup_byRegularMember_returns403() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        ChatConversation groupConv = ChatConversation.builder()
                .id("conv-group")
                .type(ConversationType.GROUP)
                .createdBy(50L) // Creator is 50L
                .memberIds(List.of(50L, 100L, 200L))
                .members(Collections.emptyList())
                .build();
        when(chatService.getConversationById("conv-group")).thenReturn(groupConv);

        mockMvcChat.perform(post("/social/conversations/conv-group/messages/msg-1/pin")
                        .header("Authorization", "Bearer token-100"))
                .andExpect(status().isForbidden());

        verify(chatService, never()).togglePinMessage(anyString(), anyString());
    }

    @Test
    @DisplayName("Direct conversation with oneself returns 400 Bad Request")
    void testChatController_directConversationWithSelf_returns400() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        mockMvcChat.perform(post("/social/conversations/direct/100")
                        .header("Authorization", "Bearer token-100"))
                .andExpect(status().isBadRequest());

        verify(chatService, never()).getOrCreateDirectConversation(anyLong(), anyString(), anyString(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("Post creation sets authorId from JWT claims, ignoring client payload")
    void testPostController_createPost_authorTakenFromJwt() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        CommunityPost savedPost = CommunityPost.builder()
                .id("post-1")
                .authorId(100L)
                .authorName("Student A")
                .content("Learning English!")
                .build();
        when(postService.createPost(any())).thenAnswer(invocation -> {
            CreatePostRequest req = invocation.getArgument(0);
            assertEquals(100L, req.getAuthorId());
            assertEquals("Student A", req.getAuthorName());
            return savedPost;
        });

        CreatePostRequest clientReq = new CreatePostRequest();
        clientReq.setContent("Learning English!");
        clientReq.setAuthorId(9999L); // Client attempts to spoof

        mockMvcPost.perform(post("/social/posts")
                        .header("Authorization", "Bearer token-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(clientReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        verify(postService).createPost(argThat(r -> r.getAuthorId().equals(100L)));
    }

    @Test
    @DisplayName("Non-author non-admin deleting post returns 403 Forbidden")
    void testPostController_deletePost_byNonAuthor_returns403() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xoá bài viết này"))
                .when(postService).deletePost("post-1", 100L, false);

        mockMvcPost.perform(delete("/social/posts/post-1")
                        .header("Authorization", "Bearer token-100")
                        .queryParam("isAdmin", "true")) // Client attempts to spoof isAdmin
                .andExpect(status().isForbidden());

        // Verifies isAdmin was passed as FALSE because actor's role is STUDENT
        verify(postService).deletePost("post-1", 100L, false);
    }

    @Test
    @DisplayName("Self friend request returns 400 Bad Request")
    void testFriendController_selfFriendRequest_returns400() throws Exception {
        when(identityService.requireUser(anyString())).thenReturn(studentUser);

        FriendRequestDto req = new FriendRequestDto();
        req.setAddresseeId(100L); // studentUser is 100L

        mockMvcFriend.perform(post("/social/friends/request")
                        .header("Authorization", "Bearer token-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        verify(friendshipService, never()).sendFriendRequest(any());
    }

    @Test
    @DisplayName("Student attempting to access admin report stats returns 403 Forbidden")
    void testAdminReportController_studentAccess_returns403() throws Exception {
        when(identityService.requireAdmin(anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Yêu cầu quyền Quản trị viên (ADMIN)"));

        mockMvcAdminReport.perform(get("/api/v1/admin/reports/stats")
                        .header("Authorization", "Bearer token-student"))
                .andExpect(status().isForbidden());

        verify(reportService, never()).getReportStats();
    }

    @Test
    @DisplayName("Admin accessing admin report stats succeeds")
    void testAdminReportController_adminAccess_succeeds() throws Exception {
        when(identityService.requireAdmin(anyString())).thenReturn(adminUser);

        com.englishsmart.social.dto.response.AdminReportStatsDTO stats =
                com.englishsmart.social.dto.response.AdminReportStatsDTO.builder()
                        .pendingCount(5L)
                        .resolvedCount(10L)
                        .totalReports(15L)
                        .violationRate(1.5)
                        .build();
        when(reportService.getReportStats()).thenReturn(stats);

        mockMvcAdminReport.perform(get("/api/v1/admin/reports/stats")
                        .header("Authorization", "Bearer token-admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.pendingCount").value(5));

        verify(reportService).getReportStats();
    }
}
