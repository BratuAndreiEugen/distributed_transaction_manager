package com.example.mfpc.repo;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionClientRepository {
    private final JdbcTemplate db1;
    private final JdbcTemplate db2;

    public TransactionClientRepository(
            @Qualifier("jdbcTemplate1") JdbcTemplate db1,
            @Qualifier("jdbcTemplate2") JdbcTemplate db2) {
        this.db1 = db1;
        this.db2 = db2;
    }
}
