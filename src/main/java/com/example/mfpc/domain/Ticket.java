package com.example.mfpc.domain;

import lombok.*;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Ticket {
    private UUID id;
    private Integer seatNumber;
    private UUID userId;
    private UUID flightId;

    public Ticket(Integer seatNumber, UUID userId, UUID flightId) {
        this.seatNumber = seatNumber;
        this.userId = userId;
        this.flightId = flightId;
    }
}
