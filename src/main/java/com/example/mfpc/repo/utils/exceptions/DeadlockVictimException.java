package com.example.mfpc.repo.utils.exceptions;

public class DeadlockVictimException extends RuntimeException {
    public DeadlockVictimException(String message) {
        super(message);
    }
}
