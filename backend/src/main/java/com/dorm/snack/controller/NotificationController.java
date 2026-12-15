package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.entity.Notification;
import com.dorm.snack.security.SecurityUtils;
import com.dorm.snack.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "09 站内信", description = "站内通知与未读数")
@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "我的通知")
    @GetMapping
    public ApiResponse<List<Notification>> list(@RequestParam(defaultValue = "30") int limit) {
        return ApiResponse.ok(notificationService.listFor(SecurityUtils.current(), Math.min(limit, 100)));
    }

    @Operation(summary = "未读数")
    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> unread() {
        return ApiResponse.ok(Map.of("count", notificationService.unreadCount(SecurityUtils.current())));
    }

    @Operation(summary = "标记已读")
    @PostMapping("/{id}/read")
    public ApiResponse<Void> read(@PathVariable Long id) {
        notificationService.markRead(SecurityUtils.current(), id);
        return ApiResponse.ok(null);
    }

    @Operation(summary = "全部已读")
    @PostMapping("/read-all")
    public ApiResponse<Void> readAll() {
        notificationService.markAllRead(SecurityUtils.current());
        return ApiResponse.ok(null);
    }
}
