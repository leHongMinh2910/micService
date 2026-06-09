package com.example.paymentservice.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.paymentservice.dto.SepayWebhookDTO;
import com.example.paymentservice.service.PaymentService;

@RestController

@RequestMapping("/sepay")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody SepayWebhookDTO data) {

        System.out.println("=== WEBHOOK RECEIVED ===");
        System.out.println("Số tiền: " + data.getTransferAmount());
        System.out.println("Nội dung: " + data.getContent());
        System.out.println("Loại: " + data.getTransferType());

        // 🚀 đẩy toàn bộ logic sang service
        paymentService.handleWebhook(data);

        return ResponseEntity.ok("ok");
    }
}