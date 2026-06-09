package com.example.ticket_service.Controller;

import java.util.List;

import com.example.ticket_service.DTO.RequestOrderDTO;
import com.example.ticket_service.DTO.TicketSummaryDTO;
import com.example.ticket_service.Service.TicketService;
import com.example.ticket_service.kafka.BookingProducer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TicketController {

    @Autowired
    private BookingProducer bookingProducer;

    @Autowired
    private TicketService ticketService;

    @GetMapping("/ticket/get")
    public List<TicketSummaryDTO> getAllTicket() {
        return ticketService.getAllTickets();
    }

    @PostMapping("/order")
    public String orderTicket(@RequestBody RequestOrderDTO dto) {
        Long userId = (Long) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        dto.setUserId(userId.intValue());
        bookingProducer.sendBooking(dto);

        return "Booking request accepted!";
    }
}