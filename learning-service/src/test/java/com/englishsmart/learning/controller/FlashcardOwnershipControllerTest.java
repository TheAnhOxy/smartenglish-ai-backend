package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;
import com.englishsmart.learning.exception.GlobalExceptionHandling;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.security.AuthenticatedUser;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.service.FlashcardDeckService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FlashcardOwnershipControllerTest {

    private MockMvc mockMvc;

    @Mock
    private FlashcardDeckService flashcardDeckService;

    @Mock
    private JwtIdentityService identityService;

    @InjectMocks
    private FlashcardDeckController flashcardDeckController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(flashcardDeckController)
                .setControllerAdvice(new GlobalExceptionHandling())
                .build();
    }

    @Test
    @DisplayName("Không có token -> 401 Unauthorized")
    void missingToken_returns401() throws Exception {
        when(identityService.requireUser(null))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập"));

        mockMvc.perform(get("/learning/decks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("User A truy cập deck của mình -> 200 OK")
    void getDeckById_ownerAccess_returns200() throws Exception {
        String token = "Bearer token.userA";
        when(identityService.requireUser(token)).thenReturn(new AuthenticatedUser(100L, "STUDENT", "User A"));
        when(flashcardDeckService.getDeckById(100L, 5L)).thenReturn(
                DeckResponseDTO.builder()
                        .id(5L)
                        .name("Deck của tôi")
                        .build()
        );

        mockMvc.perform(get("/learning/decks/5")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.name").value("Deck của tôi"));
    }

    @Test
    @DisplayName("User A cố ý xem deck riêng tư của User B -> 403 Forbidden")
    void getDeckById_nonOwnerPrivateDeck_returns403() throws Exception {
        String token = "Bearer token.userA";
        when(identityService.requireUser(token)).thenReturn(new AuthenticatedUser(100L, "STUDENT", "User A"));
        when(flashcardDeckService.getDeckById(100L, 999L))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập bộ thẻ này"));

        mockMvc.perform(get("/learning/decks/999")
                        .header("Authorization", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Bạn không có quyền truy cập bộ thẻ này"));
    }

    @Test
    @DisplayName("User A cố ý sửa deck của User B -> 403 Forbidden")
    void updateDeck_nonOwner_returns403() throws Exception {
        String token = "Bearer token.userA";
        when(identityService.requireUser(token)).thenReturn(new AuthenticatedUser(100L, "STUDENT", "User A"));
        when(flashcardDeckService.updateDeck(eq(100L), eq(999L), any(DeckRequestDTO.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền chỉnh sửa bộ thẻ này"));

        mockMvc.perform(put("/learning/decks/999")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Hack Tên Bộ Thẻ"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Bạn không có quyền chỉnh sửa bộ thẻ này"));
    }

    @Test
    @DisplayName("User thường cố ý gọi API Admin để xem deck của người khác -> 403 Forbidden")
    void getAdminUserDecks_nonAdmin_returns403() throws Exception {
        String token = "Bearer token.student";
        when(identityService.requireAdmin(token))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Yêu cầu quyền Quản trị viên (ADMIN)"));

        mockMvc.perform(get("/learning/decks/admin/users/200")
                        .header("Authorization", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Admin gọi API Admin để xem deck của user khác -> 200 OK")
    void getAdminUserDecks_admin_returns200() throws Exception {
        String token = "Bearer token.admin";
        when(identityService.requireAdmin(token)).thenReturn(new AuthenticatedUser(1L, "ADMIN", "Administrator"));
        when(flashcardDeckService.getUserDecks(200L)).thenReturn(List.of(
                DeckResponseDTO.builder().id(12L).name("Deck của học viên 200").build()
        ));

        mockMvc.perform(get("/learning/decks/admin/users/200")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data[0].name").value("Deck của học viên 200"));
    }
}
