package com.example.mfpc.domain;

import lombok.*;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Flight {
    private UUID id;
    private String departure;
    private String destination;
    private String airline;
    private String departureDate;
    private String arrivalDate;
    private Integer totalSeats;
    private Integer availableSeats;
    private Integer price;

    public Flight(String departure, String destination, String airline, String departureDate, String arrivalDate, Integer totalSeats, Integer availableSeats, Integer price) {
        this.departure = departure;
        this.destination = destination;
        this.airline = airline;
        this.departureDate = departureDate;
        this.arrivalDate = arrivalDate;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.price = price;
    }
}
