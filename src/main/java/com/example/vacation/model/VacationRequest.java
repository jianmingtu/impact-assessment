package com.example.vacation.model;

import com.example.vacation.dto.VacationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "vacation_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VacationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // CHANGED: Replace UUID authorId with Employee entity
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private Employee employee;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VacationStatus status = VacationStatus.PENDING;

    @Column(name = "resolved_by")
    private UUID resolvedBy; // The manager ID who approved/rejected

    @NotNull
    @Column(name = "request_created_at", nullable = false, updatable = false)
    private Instant requestCreatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @NotNull
    @Column(name = "vacation_start_date", nullable = false)
    private LocalDate vacationStartDate;

    @NotNull
    @Column(name = "vacation_end_date", nullable = false)
    private LocalDate vacationEndDate;

    @Column(nullable = true)
    private String comment;

    /**
     * Helper method to calculate the duration of the request in calendar days.
     * Business Rule: Inclusive of start and end dates.
     */
    public long getDurationInDays() {
        if (vacationStartDate == null || vacationEndDate == null) {
            return 0;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(vacationStartDate, vacationEndDate) + 1;
    }
}