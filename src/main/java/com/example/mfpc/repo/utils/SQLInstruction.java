package com.example.mfpc.repo.utils;

import lombok.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class SQLInstruction {
    private String instructionString;
    private List<Object> instructionParams;
    private String rollbackString;
    private List<Object> rollbackParams;
    private String tableName;
    private UUID resourceId;
    private Boolean executed;
    private JdbcTemplate dbClient;
    private Boolean multipleRows = false;
}
