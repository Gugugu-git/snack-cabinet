package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dorm.snack.entity.Notification;
import com.dorm.snack.mapper.NotificationMapper;
import com.dorm.snack.security.LoginUser;
import com.dorm.snack.websocket.AlertWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationMapper notificationMapper;
    private final AlertWebSocketHandler webSocketHandler;

    public void toRole(String role, String type, String title, String content, String refType, Long refId) {
        Notification n = new Notification();
        n.setRoleTarget(role);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRefType(refType);
        n.setRefId(refId);
        n.setReadFlag(0);
        n.setCreatedAt(LocalDateTime.now());
        notificationMapper.insert(n);
        if ("ADMIN".equals(role)) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "LOW_STOCK".equals(type) ? "ALERT" : "NOTIFY");
            payload.put("noticeType", type);
            payload.put("title", title);
            payload.put("content", content);
            payload.put("refId", refId);
            payload.put("time", LocalDateTime.now().toString());
            webSocketHandler.sendToAdmins(payload);
        }
    }

    public void toUser(Long userId, String type, String title, String content, String refType, Long refId) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRefType(refType);
        n.setRefId(refId);
        n.setReadFlag(0);
        n.setCreatedAt(LocalDateTime.now());
        notificationMapper.insert(n);
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "NOTIFY");
        payload.put("noticeType", type);
        payload.put("title", title);
        payload.put("content", content);
        webSocketHandler.sendToUser(userId, payload);
    }

    public List<Notification> listFor(LoginUser user, int limit) {
        LambdaQueryWrapper<Notification> q = new LambdaQueryWrapper<Notification>()
                .and(w -> w.eq(Notification::getUserId, user.getId())
                        .or().eq(Notification::getRoleTarget, user.getRole()))
                .orderByDesc(Notification::getId)
                .last("LIMIT " + limit);
        return notificationMapper.selectList(q);
    }

    public long unreadCount(LoginUser user) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .and(w -> w.eq(Notification::getUserId, user.getId())
                        .or().eq(Notification::getRoleTarget, user.getRole()))
                .eq(Notification::getReadFlag, 0));
    }

    public void markRead(LoginUser user, Long id) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, id)
                .and(w -> w.eq(Notification::getUserId, user.getId())
                        .or().eq(Notification::getRoleTarget, user.getRole()))
                .set(Notification::getReadFlag, 1));
    }

    public void markAllRead(LoginUser user) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .and(w -> w.eq(Notification::getUserId, user.getId())
                        .or().eq(Notification::getRoleTarget, user.getRole()))
                .set(Notification::getReadFlag, 1));
    }
}
