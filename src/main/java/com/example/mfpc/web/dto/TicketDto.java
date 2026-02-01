package com.example.mfpc.web.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class TicketDto {
    private Integer seatNumber;
    private UUID userId;
    private UUID flightId;
    private String insuranceType;
    private String endDate;
}
