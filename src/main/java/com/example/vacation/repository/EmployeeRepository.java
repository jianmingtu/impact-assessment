package com.example.vacation.repository;

import com.example.vacation.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    /**
     * Finds an employee by their unique ID.
     * Useful for verifying existence during request creation or manager review.
     */
    Optional<Employee> findById(UUID id);

    /**
     * Checks if an employee exists by their ID.
     */
    boolean existsById(UUID id);
}
