package com.example.mfpc.domain.enums;

import lombok.Getter;

@Getter
public enum InsuranceType {
    HEALTH("HEALTH"),
    DAMAGES("DAMAGES");

    private final String value;

    InsuranceType(String value) {
        this.value = value;
    }

}
