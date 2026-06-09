package com.example.orderService.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderPaidMessage {
    private Long orderId;
    private Double amount;
    private String referenceCode;
    private String status; // PAID
}