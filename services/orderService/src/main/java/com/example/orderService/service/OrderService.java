package com.example.orderService.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.orderService.config.KafkaConfig;
import com.example.orderService.dto.BookingResultMessage;
import com.example.orderService.dto.OrderCreatedMessage;
import com.example.orderService.dto.OrderFailedMessage;
import com.example.orderService.entity.OrderEntity;
import com.example.orderService.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private static final String QR_TEMPLATE = "https://qr.sepay.vn/img?acc=VQRQAIGTS4070&bank=MBBank&amount=%s&des=%s&template=compact";
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_COMPLETED = "COMPLETED";
    private static final String STATUS_FAILED = "FAILED";

    private final OrderRepository orderRepository;
    private final NotificationEventProducer notificationEventProducer;
    private final KafkaTemplate<String, OrderFailedMessage> orderFailKafkaTemplate;

    @Value("${order.timeout.minutes:5}")
    private long orderTimeoutMinutes;

    @Value("${order.qr.ttl-seconds:60}")
    private long qrTtlSeconds;

    @Transactional
    public void handleBookingReply(BookingResultMessage bookingResult) {
        Map<String, String> payload = parsePayload(bookingResult.getPayload());
        Long userId = Long.parseLong(payload.getOrDefault("userId", "0"));
        Integer ticketId = Integer.parseInt(payload.getOrDefault("ticketId", "0"));
        Integer quantity = Integer.parseInt(payload.getOrDefault("quantity", "0"));

        if (!"RESERVED".equalsIgnoreCase(bookingResult.getStatus())) {
            notificationEventProducer.publishOrderUpdate(OrderCreatedMessage.builder()
                    .userId(userId)
                    .ticketId(ticketId)
                    .quantity(quantity)
                    .status(bookingResult.getStatus())
                    .eventType("ORDER_REJECTED")
                    .message("Dat ve that bai: " + bookingResult.getStatus())
                    .build());
            return;
        }

        double totalAmount = Double.parseDouble(payload.getOrDefault("totalAmount", "0"));

        OrderEntity order = new OrderEntity();
        order.setUserId(userId);
        order.setTicketId(ticketId);
        order.setQuantity(quantity);
        order.setTotalAmount(totalAmount);
        order.setStatus(STATUS_PENDING);
        order.setPaymentRef(bookingResult.getPaymentRef());
        order.setTransferContent("ORDER-PLACEHOLDER");

        OrderEntity savedOrder = orderRepository.save(order);
        savedOrder.setTransferContent(String.valueOf(savedOrder.getId()));
        OrderEntity finalOrder = orderRepository.save(savedOrder);

        notificationEventProducer.publishOrderUpdate(
                buildOrderMessage(finalOrder, "ORDER_CREATED", "Tao order pending thanh cong"));
    }

    public List<OrderEntity> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void markOrderAsCompleted(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> {
                    log.error("Order not found: {}", orderId);
                    return new RuntimeException("Order not found: " + orderId);
                });

        if (STATUS_COMPLETED.equalsIgnoreCase(order.getStatus())) {
            return;
        }

        if (STATUS_FAILED.equalsIgnoreCase(order.getStatus())) {
            log.warn("Order {} already FAILED, skip COMPLETED transition", orderId);
            return;
        }

        order.setStatus(STATUS_COMPLETED);
        OrderEntity savedOrder = orderRepository.save(order);
        log.info("Order {} marked as COMPLETED", orderId);
        notificationEventProducer.publishOrderUpdate(
                buildOrderMessage(savedOrder, "ORDER_PAID", "Thanh toan thanh cong"));
    }

    @Transactional
    public void failExpiredPendingOrders() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(orderTimeoutMinutes);
        List<OrderEntity> expiredOrders = orderRepository.findByStatusInAndCreatedAtBefore(List.of(STATUS_PENDING),
                threshold);

        for (OrderEntity order : expiredOrders) {
            failOrder(order);
        }

        if (!expiredOrders.isEmpty()) {
            log.info("Marked {} expired orders as FAILED", expiredOrders.size());
        }
    }

    private void failOrder(OrderEntity order) {
        if (STATUS_COMPLETED.equalsIgnoreCase(order.getStatus()) || STATUS_FAILED.equalsIgnoreCase(order.getStatus())) {
            return;
        }

        order.setStatus(STATUS_FAILED);
        OrderEntity savedOrder = orderRepository.save(order);

        OrderFailedMessage failedMessage = OrderFailedMessage.builder()
                .orderId(savedOrder.getId())
                .userId(savedOrder.getUserId())
                .ticketId(savedOrder.getTicketId())
                .quantity(savedOrder.getQuantity())
                .status(savedOrder.getStatus())
                .message("Order timeout sau 5 phut chua thanh toan")
                .build();

        orderFailKafkaTemplate.send(KafkaConfig.ORDER_FAIL_TOPIC, String.valueOf(savedOrder.getId()), failedMessage);
        notificationEventProducer.publishOrderUpdate(
                buildOrderMessage(savedOrder, "ORDER_FAILED", failedMessage.getMessage()));
    }

    private OrderCreatedMessage buildOrderMessage(OrderEntity order, String eventType, String message) {
        return OrderCreatedMessage.builder()
                .orderId(order.getId())
                .userId(order.getUserId())
                .ticketId(order.getTicketId())
                .quantity(order.getQuantity())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .transferContent(order.getTransferContent())
                .paymentRef(order.getPaymentRef())
                .qrImageUrl(STATUS_PENDING.equalsIgnoreCase(order.getStatus())
                        ? buildQrImageUrl(order.getTotalAmount(), order.getTransferContent())
                        : null)
                .message(message)
                .eventType(eventType)
                .createdAt(order.getCreatedAt())
                .qrExpiresAt(resolveQrExpiresAt(order))
                .build();
    }

    private LocalDateTime resolveQrExpiresAt(OrderEntity order) {
        if (order.getCreatedAt() == null) {
            return null;
        }
        return order.getCreatedAt().plusSeconds(qrTtlSeconds);
    }

    private String buildQrImageUrl(double totalAmount, String transferContent) {
        String paymentContent = URLEncoder.encode("webbongda" + transferContent + "webbongda", StandardCharsets.UTF_8);
        String amount = String.valueOf((long) totalAmount);
        return QR_TEMPLATE.formatted(amount, paymentContent);
    }

    private Map<String, String> parsePayload(String rawPayload) {
        Map<String, String> values = new HashMap<>();
        if (rawPayload == null || rawPayload.isBlank()) {
            return values;
        }

        String[] pairs = rawPayload.split(",");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                values.put(keyValue[0].trim(), keyValue[1].trim());
            }
        }
        return values;
    }
}
