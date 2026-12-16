package com.auca.school_management_system.config;

import java.sql.Connection;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Normalizes legacy exam status values (PREPARED/DONE) in PostgreSQL to the active ExamStatus enum.
 */
@Component
public class ExamStatusMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public ExamStatusMigrationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String dbName = jdbcTemplate.execute((Connection conn) -> conn.getMetaData().getDatabaseProductName());
        if (dbName == null || !dbName.toLowerCase().contains("postgresql")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE exam DROP CONSTRAINT IF EXISTS exam_status_check");
        jdbcTemplate.update("UPDATE exam SET status = 'PLANNED' WHERE status = 'PREPARED'");
        jdbcTemplate.update("UPDATE exam SET status = 'WRITTEN' WHERE status = 'DONE'");
        jdbcTemplate.execute(
                "ALTER TABLE exam ADD CONSTRAINT exam_status_check "
                        + "CHECK (status IN ('PLANNED', 'WRITTEN', 'MARKED', 'VOIDED'))");
    }
}
