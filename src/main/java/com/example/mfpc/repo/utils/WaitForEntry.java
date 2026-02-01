package com.example.mfpc.repo.utils;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
@Builder
public class WaitForEntry {
    private Integer owningTransactionId;
    private Set<Integer> waitingTransactionIds;
    private String table;
    private UUID recordId;
}
