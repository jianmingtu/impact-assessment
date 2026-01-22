package com.example.vacation.service;

import com.example.vacation.dto.request.CreateVacationRequestDTO;
import com.example.vacation.dto.response.RemainingDaysResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.dto.VacationStatus;
import com.example.vacation.exception.BadRequestException;
import com.example.vacation.model.*;
import java.util.List;
import java.util.UUID;

public interface VacationService {
    RemainingDaysResponseDTO getRemainingDays(UUID employeeId, int year);

    VacationResponseDTO createRequest(UUID workerId, CreateVacationRequestDTO dto)
            throws BadRequestException;

    List<VacationResponseDTO> getRequestsByEmployee(UUID employeeId, VacationStatus status);

    VacationResponseDTO getRequestByIdAndEmployee(UUID requestId, UUID employeeId)
            throws BadRequestException;

    VacationResponseDTO mapToResponse(VacationRequest entity);
}