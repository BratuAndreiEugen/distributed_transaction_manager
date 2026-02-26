package com.example.mfpc.repo.utils.enums;

import lombok.Getter;

@Getter
public enum TransactionStatus {
    ACTIVE("ACTIVE"),
    ABORTED("ABORTED"),
    COMMITTED("COMMITTED");

    private final String value;

    TransactionStatus(String value) {
        this.value = value;
    }
}
