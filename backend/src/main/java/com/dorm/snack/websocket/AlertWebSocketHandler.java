package com.dorm.snack.websocket;

import com.dorm.snack.security.JwtUtil;
import com.dorm.snack.security.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * 站内实时提醒：低库存告警推送给管理员，订单/支付状态推送给下单用户。
 * 连接地址：ws://host/ws/alerts?token=JWT
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlertWebSocketHandler extends TextWebSocketHandler {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    private static final Map<Long, Set<WebSocketSession>> USER_SESSIONS = new ConcurrentHashMap<>();
    private static final Set<WebSocketSession> ADMIN_SESSIONS = new CopyOnWriteArraySet<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        LoginUser user = resolve(session);
        if (user == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("invalid token"));
            return;
        }
        session.getAttributes().put("user", user);
        if ("ADMIN".equals(user.getRole())) {
            ADMIN_SESSIONS.add(session);
        } else {
            USER_SESSIONS.computeIfAbsent(user.getId(), k -> new CopyOnWriteArraySet<>()).add(session);
        }
        session.sendMessage(new TextMessage("{\"type\":\"CONNECTED\",\"message\":\"实时提醒已连接\"}"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        ADMIN_SESSIONS.remove(session);
        USER_SESSIONS.values().forEach(set -> set.remove(session));
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.debug("websocket 传输异常: {}", exception.getMessage());
    }

    private LoginUser resolve(WebSocketSession session) {
        try {
            URI uri = session.getUri();
            if (uri == null || uri.getQuery() == null) {
                return null;
            }
            for (String kv : uri.getQuery().split("&")) {
                if (kv.startsWith("token=")) {
                    return jwtUtil.parse(java.net.URLDecoder.decode(kv.substring(6), "UTF-8"));
                }
            }
        } catch (Exception e) {
            log.debug("websocket token 解析失败: {}", e.getMessage());
        }
        return null;
    }

    public void sendToAdmins(Object payload) {
        String json = toJson(payload);
        ADMIN_SESSIONS.removeIf(s -> !s.isOpen());
        ADMIN_SESSIONS.forEach(s -> send(s, json));
    }

    public void sendToUser(Long userId, Object payload) {
        Set<WebSocketSession> sessions = USER_SESSIONS.get(userId);
        if (sessions == null) {
            return;
        }
        String json = toJson(payload);
        sessions.removeIf(s -> !s.isOpen());
        sessions.forEach(s -> send(s, json));
    }

    private void send(WebSocketSession session, String json) {
        try {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (Exception e) {
            log.debug("websocket 推送失败: {}", e.getMessage());
        }
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            return "{\"type\":\"ERROR\"}";
        }
    }
}
