package com.example.mfpc.domain;

import com.example.mfpc.domain.enums.InsuranceType;
import lombok.*;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class TravelInsurance {
    private UUID id;
    private String holderFullName;
    private String destination;
    private String startDate;
    private String endDate;
    private InsuranceType insuranceType;

    public TravelInsurance(String holderFullName, String destination, String startDate, String endDate, InsuranceType insuranceType) {
        this.holderFullName = holderFullName;
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        this.insuranceType = insuranceType;
    }
}
