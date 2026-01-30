package com.example.mfpc.web;

import com.example.mfpc.domain.Flight;
import com.example.mfpc.domain.Ticket;
import com.example.mfpc.domain.TravelInsurance;
import com.example.mfpc.domain.User;
import com.example.mfpc.repo.TestTransactionClientRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/test")
public class TestController {

    private final TestTransactionClientRepository repo;

    public TestController(TestTransactionClientRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/users")
    public List<User> getAllUsers(){
        return repo.testGetUsers();
    }
    @GetMapping("/flights")
    public List<Flight> getAllFlights(){
        return repo.testGetFlights();
    }
    @GetMapping("/tickets")
    public List<Ticket> getAllTickets(){
        return repo.testGetTickets();
    }
    @GetMapping("/insurances")
    public List<TravelInsurance> getAllInsurances(){
        return repo.testGetInsurances();
    }
}
