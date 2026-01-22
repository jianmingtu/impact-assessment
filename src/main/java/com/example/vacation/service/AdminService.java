package com.example.vacation.service;

import com.example.vacation.dto.*;
import com.example.vacation.dto.request.DecisionRequestDTO;
import com.example.vacation.dto.response.EmployeeOverviewResponseDTO;
import com.example.vacation.dto.response.OverlapResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.model.*;
import java.util.List;
import java.util.UUID;

public interface AdminService {
    List<VacationResponseDTO> getAllRequests(VacationStatus status);
    EmployeeOverviewResponseDTO getEmployeeOverview(UUID employeeId);
    VacationResponseDTO processDecision(UUID requestId, UUID managerId, DecisionRequestDTO decision);
    List<OverlapResponseDTO> getOverlaps(int year);
    VacationResponseDTO mapToResponse(VacationRequest entity);
    String generateOverlapsCsv(int year);
}