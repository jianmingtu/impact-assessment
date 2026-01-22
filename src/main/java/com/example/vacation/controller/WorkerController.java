package com.example.vacation.controller;

import com.example.vacation.dto.request.CreateVacationRequestDTO;
import com.example.vacation.dto.response.RemainingDaysResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.dto.VacationStatus;
import com.example.vacation.exception.BadRequestException;
import com.example.vacation.service.VacationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Controller providing endpoints for employees (Workers) to manage their vacation requests.
 * All endpoints extract the employee's identity directly from the authenticated JWT
 * to ensure strict data isolation and security.
 */
@RestController
@RequestMapping("/worker")
@RequiredArgsConstructor
@Validated // Enables Bean Validation for method parameters
public class WorkerController {

    // No @Autowired needed; Lombok generates the constructor
    // and Spring uses it automatically.
    private final VacationService vacationService;

    /**
     * Extracts the 'sub' (subject) claim from the JWT and converts it to a UUID.
     * This ID corresponds to the primary key in the 'employees' table.
     */
    private UUID subjectId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    /**
     * Retrieves all vacation requests belonging to the authenticated employee.
     * @param status Optional filter to view only PENDING, APPROVED, or REJECTED requests.
     */
    @GetMapping("/requests")
    public ResponseEntity<List<VacationResponseDTO>> getRequests(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) VacationStatus status) {
        UUID employeeId = subjectId(jwt);
        return ResponseEntity.ok(vacationService.getRequestsByEmployee(employeeId, status));
    }

    /**
     * Retrieves details for a specific vacation request.
     * The service layer verifies that the request actually belongs to the calling employee.
     */
    @GetMapping("/requests/{id}")
    public ResponseEntity<VacationResponseDTO> getRequestById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) throws BadRequestException {
        UUID employeeId = subjectId(jwt);
        return ResponseEntity.ok(vacationService.getRequestByIdAndEmployee(id, employeeId));
    }

    /**
     * Fetches the vacation balance (total, taken, and remaining) for the current calendar year.
     */
    @GetMapping("/remaining-days")
    public ResponseEntity<RemainingDaysResponseDTO> getRemainingDays(@AuthenticationPrincipal Jwt jwt) {
        UUID employeeId = subjectId(jwt);
        return ResponseEntity.ok(vacationService.getRemainingDays(employeeId, LocalDate.now().getYear()));
    }

    /**
     * Submits a new vacation request.
     * @param dto Validated request body containing start/end dates and optional comments.
     * @return 201 Created and the details of the saved request.
     */
    @PostMapping("/requests")
    public ResponseEntity<VacationResponseDTO> createRequest(
            @Valid @RequestBody CreateVacationRequestDTO dto,
            @AuthenticationPrincipal Jwt jwt) throws BadRequestException {
        UUID employeeId = subjectId(jwt);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vacationService.createRequest(employeeId, dto));
    }
}