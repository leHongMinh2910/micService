package com.example.notificationService.websocket;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationSocketHandler extends TextWebSocketHandler {
    // ✅ inject trực tiếp, không cần constructor
    private final ObjectMapper objectMapper;

    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String userIdValue = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams().getFirst("userId");
        if (userIdValue == null) {
            log.warn("WebSocket connected without userId, sessionId={}", session.getId());
            return;
        }

        Long userId = Long.parseLong(userIdValue);
        sessions.computeIfAbsent(userId, ignored -> new CopyOnWriteArraySet<>()).add(session);
        log.info("Notification WebSocket connected userId={} sessionId={}", userId, session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(ws -> ws.getId().equals(session.getId()));
            return entry.getValue().isEmpty();
        });
        log.info("Notification WebSocket closed sessionId={} status={}", session.getId(), status);
    }

    public void sendToUser(Long userId, Object payload) {
        Set<WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null || userSessions.isEmpty()) {
            log.warn("No WebSocket session found for userId={}", userId);
            return;
        }

        String message;
        try {
            message = objectMapper.writeValueAsString(payload);
        } catch (IOException ex) {
            log.error("Failed to serialize notification payload for userId={}", userId, ex);
            return;
        }

        for (WebSocketSession session : userSessions) {
            if (session == null || !session.isOpen()) {
                continue;
            }
            try {
                session.sendMessage(new TextMessage(message));
            } catch (IOException ex) {
                log.error("Failed to send WebSocket notification userId={} sessionId={}",
                        userId,
                        session.getId(),
                        ex);
            }
        }
    }
}
