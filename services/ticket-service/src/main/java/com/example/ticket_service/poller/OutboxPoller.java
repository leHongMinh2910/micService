package com.example.ticket_service.poller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.example.ticket_service.Model.Outbox;
import com.example.ticket_service.Repository.OutboxRepository;
import com.example.ticket_service.kafka.BookingReplyProducer;
import com.example.ticket_service.kafka.NotificationProducer;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxPoller {

    private final OutboxRepository outboxRepository;
    private final BookingReplyProducer replyProducer;
    private final NotificationProducer notificationProducer;

    @Scheduled(fixedDelay = 1000)
    public void publishPendingOutboxEvents() {
        List<Outbox> pending = outboxRepository.findTop500ByPublishStatusOrderByCreatedAtAsc("PENDING");

        for (Outbox outbox : pending) {
            try {
                outbox.setPublishStatus("PROCESSING");
                outboxRepository.save(outbox);

                if ("SOLD_OUT".equalsIgnoreCase(outbox.getResultStatus())) {
                    notificationProducer.sendSoldOutNotification(outbox);
                } else {
                    replyProducer.sendBookingResult(outbox);
                }

                outbox.setPublishStatus("SENT");
                outboxRepository.save(outbox);
            } catch (Exception e) {
                log.error("Failed outbox id: {}", outbox.getId(), e);
                outbox.setPublishStatus("PENDING");
                outboxRepository.save(outbox);
            }
        }
    }
}
