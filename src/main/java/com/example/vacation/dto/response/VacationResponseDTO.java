package com.example.vacation.dto.response;

import com.example.vacation.dto.VacationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VacationResponseDTO {

    private UUID id;

    private UUID authorId;

    private String authorName;

    private VacationStatus status; // PENDING, APPROVED, REJECTED

    private UUID resolvedBy; // Manager ID (nullable)

    private Instant requestCreatedAt; // ISO 8601 format

    private Instant resolvedAt; // ISO 8601 format (nullable)

    private LocalDate vacationStartDate;

    private LocalDate vacationEndDate;

    private String comment;

}