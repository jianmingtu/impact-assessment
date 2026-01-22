package com.example.vacation.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeOverviewResponseDTO {

    private UUID employeeId;
    private String name;

    private int totalAllowed;
    private int takenApproved;

    // Categorized Requests
    private List<VacationResponseDTO> pendingRequests;
    private List<VacationResponseDTO> approvedRequests;
}