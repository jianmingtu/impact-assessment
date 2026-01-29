package com.example.vacation.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * DTO for reporting days where multiple vacation requests overlap.
 */
public record OverlapResponseDTO(
        LocalDate date,
        List<RequestSummary> requestsOnDate,
        long count
) {
    /**
     * Minimal summary of a vacation request for overlap reporting.
     */
    public record RequestSummary(
            UUID requestId,
            UUID employeeId,
            String employeeName,
            LocalDate vacationStartDate,
            LocalDate vacationEndDate
    ) {}
}
