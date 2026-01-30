package com.example.mfpc.web;

import com.example.mfpc.repo.TransactionClientRepository;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/scenario")
public class TransactionController {

    private final TransactionClientRepository repo;

    public TransactionController(TransactionClientRepository repo) {
        this.repo = repo;
    }


}
