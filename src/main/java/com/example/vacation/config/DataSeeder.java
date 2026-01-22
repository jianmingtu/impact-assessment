package com.example.vacation.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

/**
 * DataSeeder runs automatically after the Spring Application Context is loaded.
 * It uses JdbcTemplate to populate the H2 in-memory database with initial test data.
 * * Using raw JDBC here is "fail-safe" because it bypasses JPA entity validation
 * and lifecycle hooks, ensuring the database has a known state for testing.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public DataSeeder(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        System.out.println("🚀 Starting Fail-Safe Database Seeding...");

        try {
            // 1. Clear existing data to ensure a fresh state on every restart
            // Order matters due to Foreign Key constraints (Requests depend on Employees)
            jdbcTemplate.execute("DELETE FROM vacation_requests");
            jdbcTemplate.execute("DELETE FROM employees");

            // 2. Insert initial Employee records
            // We use hardcoded UUIDs so they are predictable for API testing (Postman/Curl)
            insertEmployee("11111111-1111-1111-1111-111111111111", "Alice Alpha", "ROLE_WORKER");
            insertEmployee("22222222-2222-2222-2222-222222222222", "Bob Beta", "ROLE_WORKER");
            insertEmployee("33333333-3333-3333-3333-333333333333", "Carol Charlie", "ROLE_MANAGER");

            System.out.println("✅ Database seeded successfully!");
        } catch (Exception e) {
            // Log the error but don't stop the application from starting
            System.err.println("❌ Seeding failed: " + e.getMessage());
        }
    }

    /**
     * Helper method to execute the SQL insert for an employee.
     * Includes default values for vacation allowance and hire date.
     */
    private void insertEmployee(String id, String name, String role) {
        jdbcTemplate.update(
                "INSERT INTO employees (id, name, role, total_vacation_days_per_year, hired_at) VALUES (?, ?, ?, ?, ?)",
                UUID.fromString(id),
                name,
                role,
                30,             // Default allowance
                LocalDate.now() // Default hire date
        );
    }
}