package com.example.notificationService.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.notificationService.config.KafkaConfig;
import com.example.notificationService.dto.OrderNotificationMessage;
import com.example.notificationService.dto.SoldOutNotificationMessage;
import com.example.notificationService.service.NotificationDispatchService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationKafkaListener {

    private final NotificationDispatchService notificationDispatchService;

    @KafkaListener(
            topics = KafkaConfig.ORDER_NOTIFICATION_TOPIC,
            groupId = "${kafka.consumer.order-notification.group-id}",
            containerFactory = "orderNotificationKafkaListenerContainerFactory")
    public void consumeOrderNotification(OrderNotificationMessage message) {
        log.info("Received order notification eventType={} orderId={}", message.getEventType(), message.getOrderId());
        notificationDispatchService.dispatchOrderNotification(message);
    }

    @KafkaListener(
            topics = KafkaConfig.SOLD_OUT_TOPIC,
            groupId = "${kafka.consumer.sold-out.group-id}",
            containerFactory = "soldOutKafkaListenerContainerFactory")
    public void consumeSoldOutNotification(SoldOutNotificationMessage message) {
        log.info("Received sold-out notification ticketId={} userId={}", message.getTicketId(), message.getUserId());
        notificationDispatchService.dispatchSoldOutNotification(message);
    }
}
