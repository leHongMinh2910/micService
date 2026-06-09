package com.example.ticket_service.Repository;

import com.example.ticket_service.Model.Ticket;

import jakarta.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Integer> {
    @Modifying
    @Transactional
    @Query("UPDATE Ticket t SET t.quantity = t.quantity - :quantity WHERE t.id = :ticketId AND t.quantity >= :quantity")
    int decreaseQuantity(Integer ticketId, Integer quantity);

    @Modifying
    @Transactional
    @Query("UPDATE Ticket t SET t.quantity = t.quantity + :quantity WHERE t.id = :ticketId")
    int increaseQuantity(Integer ticketId, Integer quantity);
}
