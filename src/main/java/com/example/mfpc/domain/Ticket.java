package com.example.mfpc.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class Ticket {
    private Integer id;
    private Integer seatNumber;
    private Integer userId;
    private Integer flightId;

    public Ticket(Integer seatNumber, Integer userId, Integer flightId) {
        this.seatNumber = seatNumber;
        this.userId = userId;
        this.flightId = flightId;
    }
}
