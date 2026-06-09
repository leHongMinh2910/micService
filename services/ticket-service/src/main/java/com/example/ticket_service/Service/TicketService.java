package com.example.ticket_service.Service;

import com.example.ticket_service.DTO.OrderFailedMessage;
import com.example.ticket_service.DTO.RequestOrderDTO;
import com.example.ticket_service.DTO.TicketSummaryDTO;
import com.example.ticket_service.Model.Outbox;
import com.example.ticket_service.Model.Ticket;
import com.example.ticket_service.Repository.OutboxRepository;
import com.example.ticket_service.Repository.TicketRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TicketService {

    private final TicketRepository ticketRepository;
    private final OutboxRepository outboxRepository;

    public List<TicketSummaryDTO> getAllTickets() {
        return ticketRepository.findAll().stream()
                .map(ticket -> new TicketSummaryDTO(
                        ticket.getId(),
                        ticket.getStandsDetail(),
                        ticket.getPrice(),
                        ticket.getQuantity(),
                        ticket.getMatch().getId(),
                        ticket.getMatch().getMatchName()))
                .toList();
    }

    @Transactional
    public void processBooking(RequestOrderDTO dto) {
        int updated = ticketRepository.decreaseQuantity(dto.getTicketId(), dto.getQuantity());

        Outbox outbox = new Outbox();
        outbox.setCreatedAt(LocalDateTime.now());
        outbox.setTicketId(dto.getTicketId());
        outbox.setPublishStatus("PENDING");

        if (updated == 0) {
            outbox.setPaymentRef(null);
            outbox.setResultStatus("SOLD_OUT");
            outbox.setPayload(String.format("userId=%d,ticketId=%d,quantity=%d",
                    dto.getUserId(), dto.getTicketId(), dto.getQuantity()));
        } else {
            Ticket ticket = ticketRepository.findById(dto.getTicketId())
                    .orElseThrow(() -> new RuntimeException("Ticket not found"));

            double totalAmount = ticket.getPrice() * dto.getQuantity();

            String paymentRef = String.format("VE%d-USR%d-%s",
                    dto.getTicketId(), dto.getUserId(),
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));

            outbox.setPaymentRef(paymentRef);
            outbox.setResultStatus("RESERVED");
            outbox.setPayload(String.format("userId=%d,ticketId=%d,quantity=%d,totalAmount=%.0f",
                    dto.getUserId(), dto.getTicketId(), dto.getQuantity(), totalAmount));
        }

        outboxRepository.save(outbox);
        log.info("Booking processed for ticketId={}, resultStatus={}", dto.getTicketId(), outbox.getResultStatus());
    }

    @Transactional
    public void restoreInventory(OrderFailedMessage message) {
        int updated = ticketRepository.increaseQuantity(message.getTicketId(), message.getQuantity());
        if (updated == 0) {
            log.warn("No ticket row restored for orderId={}, ticketId={}", message.getOrderId(), message.getTicketId());
            return;
        }

        log.info("Restored quantity={} for ticketId={} because orderId={} failed",
                message.getQuantity(), message.getTicketId(), message.getOrderId());
    }
}
