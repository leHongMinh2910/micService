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
public class SoldOutNotificationMessage {
    private Long userId;
    private Integer ticketId;
    private Integer quantity;
    private String status;
    private String eventType;
    private String message;
    private LocalDateTime createdAt;
}
