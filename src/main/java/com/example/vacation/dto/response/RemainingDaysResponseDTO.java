package com.example.vacation.dto.response;

import lombok.*;

import java.util.UUID;

/**
 * DTO for communicating the vacation balance of an employee.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemainingDaysResponseDTO {

    private UUID employeeId;
    private int year;
    private int totalAllowed;
    private int takenApproved;
    private int remaining;
}