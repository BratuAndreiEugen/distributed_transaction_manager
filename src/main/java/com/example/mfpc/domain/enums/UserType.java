package com.example.mfpc.domain.enums;

import lombok.Getter;

@Getter
public enum UserType {
    CUSTOMER("CUSTOMER"),
    ADMIN("ADMIN");

    private final String value;

    private UserType(String value) {
        this.value = value;
    }
}
