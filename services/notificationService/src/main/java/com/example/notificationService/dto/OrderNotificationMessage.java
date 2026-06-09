package com.example.notificationService.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderNotificationMessage {
    private Long orderId;
    private Long userId;
    private Integer ticketId;
    private Integer quantity;
    private Double totalAmount;
    private String status;
    private String transferContent;
    private String paymentRef;
    private String qrImageUrl;
    private String message;
    private String eventType;
    private LocalDateTime createdAt;
    private LocalDateTime qrExpiresAt;
}
