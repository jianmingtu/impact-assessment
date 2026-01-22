package com.example.vacation.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employees")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(nullable = false)
    private String name;

    @NotNull
    @Column(nullable = false)
    private String role; // "ROLE_WORKER" or "ROLE_MANAGER"

    @Builder.Default
    @Column(name = "total_vacation_days_per_year", nullable = false)
    private int totalVacationDaysPerYear = 30;

    @Column(name = "hired_at")
    private LocalDate hiredAt;
}