package com.example.ticket_service.DTO;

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
public class OrderFailedMessage {
    private Long orderId;
    private Long userId;
    private Integer ticketId;
    private Integer quantity;
    private String status;
    private String message;
}
