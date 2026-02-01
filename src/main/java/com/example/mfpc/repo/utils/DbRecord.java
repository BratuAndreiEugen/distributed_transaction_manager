package com.example.mfpc.repo.utils;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
@Builder
public class DbRecord {
    private String table;
    private Integer rowNumber;
    private UUID resourceId;

    public DbRecord(String table, UUID resourceId) {
        this.table = table;
        this.resourceId = resourceId;
    }

}
