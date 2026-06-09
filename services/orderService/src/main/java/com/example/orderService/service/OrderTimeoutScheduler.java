package com.example.orderService.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderTimeoutScheduler {

    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${order.timeout.scheduler-ms:300000}")
    public void failExpiredOrders() {
        orderService.failExpiredPendingOrders();
    }
}
