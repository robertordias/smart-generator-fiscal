package br.com.fiscal.repository;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

@Repository
public class HealthRepository {
    private final JdbcOperations db;

    public HealthRepository(JdbcOperations db) {
        this.db = db;
    }

    public boolean available() {
        try {
            return Integer.valueOf(1).equals(db.queryForObject("SELECT 1", Integer.class));
        } catch (org.springframework.dao.DataAccessException ex) {
            return false;
        }
    }
}
