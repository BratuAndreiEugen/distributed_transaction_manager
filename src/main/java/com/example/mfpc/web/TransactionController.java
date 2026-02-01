package com.example.mfpc.web;

import com.example.mfpc.domain.Flight;
import com.example.mfpc.repo.TransactionClientRepository;
import com.example.mfpc.web.dto.TicketDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.UUID;

@RestController
@RequestMapping("/")
public class TransactionController {

    private final TransactionClientRepository repo;

    public TransactionController(TransactionClientRepository repo) {
        this.repo = repo;
    }

    @PostMapping("/tickets")
    public ResponseEntity<?> simpleBuyTicket(@RequestBody TicketDto ticketDto) {
        try {
            repo.simpleBuyTicket(ticketDto.getUserId(), ticketDto.getFlightId(), ticketDto.getSeatNumber(), false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @PostMapping("/tickets/sleepy")
    public ResponseEntity<?> sleepySimpleBuyTicket(@RequestBody TicketDto ticketDto) {
        try {
            repo.simpleBuyTicket(ticketDto.getUserId(), ticketDto.getFlightId(), ticketDto.getSeatNumber(), true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @GetMapping("/flights")
    public ResponseEntity<?> getAllFlights() {
        try {
            return ResponseEntity.ok(repo.getAllFlights(false));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @GetMapping("/flights/sleepy")
    public ResponseEntity<?> sleepyGetAllFlights() {
        try {
            return ResponseEntity.ok(repo.getAllFlights(true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @PostMapping("/flights")
    public ResponseEntity<?> addFlight(@RequestBody Flight flight) {
        try {
            flight.setId(UUID.randomUUID());
            repo.addFlight(flight, false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @PostMapping("/flights/sleepy")
    public ResponseEntity<?> sleepyAddFlight(@RequestBody Flight flight) {
        try {
            flight.setId(UUID.randomUUID());
            repo.addFlight(flight, true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @DeleteMapping("/flights/{flightId}")
    public ResponseEntity<?> cancelFlight(@PathVariable String flightId) {
        try {
            repo.cancelFlight(UUID.fromString(flightId), false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return  ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @DeleteMapping("/flights/{flightId}/sleepy")
    public ResponseEntity<?> sleepyCancelFlight(@PathVariable String flightId) {
        try {
            repo.cancelFlight(UUID.fromString(flightId), true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return  ResponseEntity.status(500).body(e.getMessage());
        }
    }

}
