package com.example.mfpc.repo.utils.enums;

import lombok.Getter;

@Getter
public enum LockType {
    READ("READ"),
    WRITE("WRITE");

    private final String value;

    LockType(String value) {
        this.value = value;
    }
}
