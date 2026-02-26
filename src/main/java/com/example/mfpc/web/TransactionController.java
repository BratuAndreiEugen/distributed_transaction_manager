package com.example.mfpc.web;

import com.example.mfpc.domain.Flight;
import com.example.mfpc.domain.User;
import com.example.mfpc.domain.enums.InsuranceType;
import com.example.mfpc.repo.TransactionClientRepository;
import com.example.mfpc.web.dto.InsuredUserDto;
import com.example.mfpc.web.dto.TicketDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/")
@CrossOrigin(origins = "*")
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
            return ResponseEntity.status(500).body("[POST tickets] " + e.getMessage());
        }
    }

    @PostMapping("/tickets/sleepy")
    public ResponseEntity<?> sleepySimpleBuyTicket(@RequestBody TicketDto ticketDto) {
        try {
            repo.simpleBuyTicket(ticketDto.getUserId(), ticketDto.getFlightId(), ticketDto.getSeatNumber(), true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST tickets/sleepy] " + e.getMessage());
        }
    }

    @GetMapping("/flights")
    public ResponseEntity<?> getAllFlights() {
        try {
            return ResponseEntity.ok(repo.getAllFlights(false));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET flights] " + e.getMessage());
        }
    }

    @GetMapping("/flights/sleepy")
    public ResponseEntity<?> sleepyGetAllFlights() {
        try {
            return ResponseEntity.ok(repo.getAllFlights(true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET flights/sleepy] " + e.getMessage());
        }
    }

    @PostMapping("/flights")
    public ResponseEntity<?> addFlight(@RequestBody Flight flight) {
        try {
            flight.setId(UUID.randomUUID());
            repo.addFlight(flight, false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST flights] " + e.getMessage());
        }
    }

    @PostMapping("/flights/sleepy")
    public ResponseEntity<?> sleepyAddFlight(@RequestBody Flight flight) {
        try {
            flight.setId(UUID.randomUUID());
            repo.addFlight(flight, true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST flights/sleepy] " + e.getMessage());
        }
    }

    @DeleteMapping("/flights/{flightId}")
    public ResponseEntity<?> cancelFlight(@PathVariable String flightId) {
        try {
            repo.cancelFlight(UUID.fromString(flightId), false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return  ResponseEntity.status(500).body("[DELETE flights/{flightId}] " + e.getMessage());
        }
    }

    @DeleteMapping("/flights/{flightId}/sleepy")
    public ResponseEntity<?> sleepyCancelFlight(@PathVariable String flightId) {
        try {
            repo.cancelFlight(UUID.fromString(flightId), true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return  ResponseEntity.status(500).body("[DELETE flights/{flightId}/sleepy] " + e.getMessage());
        }
    }

    @PostMapping("/tickets/with-insurance")
    public ResponseEntity<?> buyTicketAndInsurance(@RequestBody TicketDto ticketDto) {
        try {
            repo.buyTicketAndInsurance(ticketDto.getUserId(), ticketDto.getFlightId(), ticketDto.getSeatNumber(), InsuranceType.valueOf(ticketDto.getInsuranceType()), ticketDto.getEndDate(), false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST tickets/with-insurance] " + e.getMessage());
        }
    }

    @PostMapping("/tickets/with-insurance/sleepy")
    public ResponseEntity<?> sleepyBuyTicketAndInsurance(@RequestBody TicketDto ticketDto) {
        try {
            repo.buyTicketAndInsurance(ticketDto.getUserId(), ticketDto.getFlightId(), ticketDto.getSeatNumber(), InsuranceType.valueOf(ticketDto.getInsuranceType()), ticketDto.getEndDate(), true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST tickets/with-insurance/sleepy] " + e.getMessage());
        }
    }


    @PostMapping("users/with-insurance")
    public ResponseEntity<?> addInsuredUser(@RequestBody InsuredUserDto insuredUserDto) {
        try {
            repo.addInsuredUser(insuredUserDto, false);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST users/with-insurance] " + e.getMessage());
        }
    }

    @PostMapping("users/with-insurance/sleepy")
    public ResponseEntity<?> sleepyAddInsuredUser(@RequestBody InsuredUserDto insuredUserDto) {
        try {
            repo.addInsuredUser(insuredUserDto, true);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[POST users/with-insurance/sleepy] " + e.getMessage());
        }
    }

    @GetMapping("/tickets")
    public ResponseEntity<?> getAllTickets() {
        try {

            return ResponseEntity.ok(repo.getAllTickets(false));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET tickets] " + e.getMessage());
        }
    }

    @GetMapping("/tickets/sleepy")
    public ResponseEntity<?> sleepyGetAllTickets() {
        try {
            return ResponseEntity.ok(repo.getAllTickets(true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET tickets/sleepy] " + e.getMessage());
        }
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        try {
            List<User> users = repo.getAllUsers(false);
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET users] " + e.getMessage());
        }
    }

    @GetMapping("/users/sleepy")
    public ResponseEntity<?> sleepyGetAllUsers() {
        try {
            List<User> users = repo.getAllUsers(true);
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET users/sleepy] " + e.getMessage());
        }
    }

    @GetMapping("/travel-insurances")
    public ResponseEntity<?> getAllTravelInsurances() {
        try {
            ;
            return ResponseEntity.ok(repo.getAllTravelInsurances(false));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET travel-insurances] " + e.getMessage());
        }
    }

    @GetMapping("/travel-insurances/sleepy")
    public ResponseEntity<?> sleepyGetAllTravelInsurances() {
        try {
            return ResponseEntity.ok(repo.getAllTravelInsurances(true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("[GET travel-insurances/sleepy] " + e.getMessage());
        }
    }
}
