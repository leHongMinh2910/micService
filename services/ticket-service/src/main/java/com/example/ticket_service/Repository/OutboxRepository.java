package com.example.ticket_service.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.ticket_service.Model.Outbox;

@Repository
public interface OutboxRepository extends JpaRepository<Outbox, Long> {
    List<Outbox> findTop500ByPublishStatusOrderByCreatedAtAsc(String publishStatus);
}
