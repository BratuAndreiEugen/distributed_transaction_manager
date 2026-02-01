package com.example.mfpc.web.dto;

import com.example.mfpc.domain.enums.InsuranceType;
import com.example.mfpc.domain.enums.UserType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class InsuredUserDto {
    private String fullName;
    private String email;
    private String password;
    private UserType userType;
    private InsuranceType insuranceType;
    private String startDate;
    private String endDate;
    private String continent;
}
