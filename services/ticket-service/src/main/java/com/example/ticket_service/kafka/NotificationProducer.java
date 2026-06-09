package com.example.ticket_service.kafka;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.ticket_service.Config.KafkaConfig;
import com.example.ticket_service.DTO.SoldOutNotificationMessage;
import com.example.ticket_service.Model.Outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendSoldOutNotification(Outbox outbox) {
        Map<String, String> payloadValues = parsePayload(outbox.getPayload());
        Long userId = Long.parseLong(payloadValues.getOrDefault("userId", "0"));
        Integer quantity = Integer.parseInt(payloadValues.getOrDefault("quantity", "0"));

        SoldOutNotificationMessage message = SoldOutNotificationMessage.builder()
                .userId(userId)
                .ticketId(outbox.getTicketId())
                .quantity(quantity)
                .status(outbox.getResultStatus())
                .eventType("TICKET_SOLD_OUT")
                .message("Ve ban chon da het. Vui long thu hang ghe khac.")
                .createdAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(KafkaConfig.NOTIFICATION_TOPIC, String.valueOf(userId), message)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to send sold-out notification for outboxId={}", outbox.getId(), exception);
                    } else {
                        log.info("Sent sold-out notification for outboxId={} userId={}", outbox.getId(), userId);
                    }
                });
    }

    private Map<String, String> parsePayload(String rawPayload) {
        Map<String, String> values = new HashMap<>();
        if (rawPayload == null || rawPayload.isBlank()) {
            return values;
        }

        for (String pair : rawPayload.split(",")) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                values.put(keyValue[0].trim(), keyValue[1].trim());
            }
        }
        return values;
    }
}
