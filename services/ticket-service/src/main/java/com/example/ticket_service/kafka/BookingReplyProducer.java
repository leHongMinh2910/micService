package com.example.ticket_service.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.ticket_service.Config.KafkaConfig;
import com.example.ticket_service.DTO.BookingResult;
import com.example.ticket_service.Model.Outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingReplyProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendBookingResult(Outbox outbox) {
        BookingResult result = new BookingResult(
                outbox.getResultStatus(),
                outbox.getPaymentRef(),
                outbox.getPayload());

        // int partition = Math.floorMod(outbox.getTicketId() - 1,
        // KafkaConfig.PARTITION_COUNT);
        // String key = outbox.getPaymentRef() != null ? outbox.getPaymentRef()
        // : "sold-out-ticket-" + outbox.getTicketId() + "-" + outbox.getId();
        String key = outbox.getTicketId() + "-" + outbox.getId();

        kafkaTemplate.send(KafkaConfig.REPLY_TOPIC, key, result)
                .whenComplete((metadata, exception) -> {
                    if (exception != null) {
                        log.error("Failed to send reply for outboxId={}", outbox.getId(), exception);
                    } else {
                        log.info("Reply sent for outboxId={} to partition={} with resultStatus={}",
                                outbox.getId(), outbox.getResultStatus());
                    }
                });
    }
}
