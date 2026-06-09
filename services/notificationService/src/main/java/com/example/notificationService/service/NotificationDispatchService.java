package com.example.notificationService.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.example.notificationService.dto.OrderNotificationMessage;
import com.example.notificationService.dto.SoldOutNotificationMessage;
import com.example.notificationService.websocket.NotificationSocketHandler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDispatchService {

    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationSocketHandler notificationSocketHandler;

    public void dispatchOrderNotification(OrderNotificationMessage payload) {
        Long userId = payload.getUserId();
        if (userId == null) {
            log.warn("Skip order notification without userId for orderId={}", payload.getOrderId());
            return;
        }

        messagingTemplate.convertAndSend("/topic/notifications/" + userId, payload);
        notificationSocketHandler.sendToUser(userId, payload);
    }

    public void dispatchSoldOutNotification(SoldOutNotificationMessage payload) {
        Long userId = payload.getUserId();
        if (userId == null) {
            log.warn("Skip sold-out notification without userId for ticketId={}", payload.getTicketId());
            return;
        }

        messagingTemplate.convertAndSend("/topic/notifications/" + userId, payload);
        notificationSocketHandler.sendToUser(userId, payload);
    }
}
