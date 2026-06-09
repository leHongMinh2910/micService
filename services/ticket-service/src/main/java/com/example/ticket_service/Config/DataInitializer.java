package com.example.ticket_service.Config;

import com.example.ticket_service.Model.Match;
import com.example.ticket_service.Model.Ticket;
import com.example.ticket_service.Repository.MatchRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(MatchRepository matchRepo) {
        return args -> {
            if (matchRepo.count() > 0) {
                return;
            }

            Match match = new Match();
            match.setMatchName("MU vs Chelsea");

            List<Ticket> tickets = new ArrayList<>();
            double[] prices = {100, 120, 140, 160, 180, 200, 220, 240, 260, 280};

            for (int i = 0; i < prices.length; i++) {
                Ticket ticket = new Ticket();
                ticket.setStandsDetail("ZONE-" + (i + 1));
                ticket.setPrice(prices[i]);
                ticket.setQuantity(100);
                ticket.setMatch(match);
                tickets.add(ticket);
            }

            match.setTickets(tickets);
            matchRepo.save(match);
        };
    }
}
