package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.ShopBuyRequestDTO;
import com.englishsmart.learning.dto.response.*;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.service.GamificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/learning/gamification")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Gamification & Progress Tracking", description = "APIs Hệ thống thưởng XP, Level, Bảng xếp hạng giải đấu (League), Huy hiệu, Nhiệm vụ ngày & Cửa hàng Gems")
public class GamificationController {

    private final GamificationService gamificationService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Tổng quan tiến độ & Gamification Dashboard", description = "Lấy thông tin Cấp độ (Level), tổng XP, chuỗi ngày Streak, Coins, Gems, Hearts và Giải đấu (League)")
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse> getDashboard(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        GamificationDashboardDTO dashboard = gamificationService.getDashboard(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy tổng quan tiến độ học tập thành công")
                .data(dashboard)
                .build());
    }

    @Operation(summary = "Danh sách huy hiệu (Badges System)", description = "Lấy danh sách huy hiệu thành tích đã đạt được và chưa đạt")
    @GetMapping("/badges")
    public ResponseEntity<ApiResponse> getBadges(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        List<BadgeResponseDTO> badges = gamificationService.getBadges(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách huy hiệu thành công")
                .data(badges)
                .build());
    }

    @Operation(summary = "Bảng xếp hạng giải đấu (League Leaderboard)", description = "Lấy bảng xếp hạng điểm XP tuần hiện tại theo Toàn hệ thống (global) hoặc Bạn bè (friends)")
    @GetMapping("/leaderboard")
    public ResponseEntity<ApiResponse> getLeaderboard(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestParam(defaultValue = "global") String type
    ) {
        Long targetUserId = userId;
        if (targetUserId == null && authorization != null && !authorization.isBlank()) {
            try {
                targetUserId = identityService.requireUser(authorization).id();
            } catch (Exception ignored) {}
        }
        if (targetUserId == null && authorization != null) {
            targetUserId = identityService.requireUser(authorization).id();
        }
        if (targetUserId == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập hoặc cung cấp userId"
            );
        }
        LeaderboardResponseDTO leaderboard = gamificationService.getLeaderboard(targetUserId, type);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy bảng xếp hạng thành công")
                .data(leaderboard)
                .build());
    }

    @Operation(summary = "Thử thách hằng ngày (Daily Quests)", description = "Lấy danh sách 3 nhiệm vụ ngày kèm tiến độ thực hiện")
    @GetMapping("/daily-quests")
    public ResponseEntity<ApiResponse> getDailyQuest(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        DailyQuestResponseDTO quest = gamificationService.getDailyQuest(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thử thách hằng ngày thành công")
                .data(quest)
                .build());
    }

    @Operation(summary = "Nhận thưởng thử thách hằng ngày", description = "Cộng XP và Gems thưởng vào tài khoản khi hoàn thành nhiệm vụ ngày")
    @PostMapping("/daily-quests/{id}/claim")
    public ResponseEntity<ApiResponse> claimDailyQuestReward(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long questId
    ) {
        Long userId = identityService.requireUser(authorization).id();
        GamificationDashboardDTO updated = gamificationService.claimDailyQuestReward(userId, questId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Nhận phần thưởng thử thách ngày thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Danh sách vật phẩm trong cửa hàng (Shop Items)", description = "Xem danh sách các vật phẩm mua bằng Gems: Bảo vệ chuỗi (Streak Freeze), Hồi sinh mạng (Heart Refill), Nhân đôi XP")
    @GetMapping("/shop/items")
    public ResponseEntity<ApiResponse> getShopItems() {
        List<ShopItemResponseDTO> items = gamificationService.getShopItems();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách vật phẩm cửa hàng thành công")
                .data(items)
                .build());
    }

    @Operation(summary = "Đổi vật phẩm bằng Gems/Coins", description = "Trừ Gems sở hữu và kích hoạt vật phẩm (bảo vệ Streak, hồi mạng)")
    @PostMapping("/shop/buy")
    public ResponseEntity<ApiResponse> buyShopItem(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ShopBuyRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        GamificationDashboardDTO updated = gamificationService.buyShopItem(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Mua vật phẩm thành công")
                .data(updated)
                .build());
    }
}
