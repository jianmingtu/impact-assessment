package com.example.vacation.controller;

import com.example.vacation.dto.*;
import com.example.vacation.dto.request.DecisionRequestDTO;
import com.example.vacation.dto.response.EmployeeOverviewResponseDTO;
import com.example.vacation.dto.response.OverlapResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.service.AdminService;
import com.example.vacation.service.VacationService;
import com.example.vacation.service.VacationServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Controller for Administrative and Managerial actions.
 * Access is restricted to users with the 'MANAGER' role via SecurityConfig.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor // Automatically generates constructor for final fields (Injection)
public class AdminController {

    // No @Autowired needed; Lombok generates the constructor
    // and Spring uses it automatically.
    private final VacationService vacationService;
    private final AdminService adminService;

    /**
     * Helper method to extract the unique User ID (UUID) from the JWT subject.
     */
    private UUID subjectId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    /**
     * Retrieves all vacation requests in the system.
     * @param status Optional filter (e.g., PENDING, APPROVED, REJECTED)
     */
    @GetMapping("/requests")
    public ResponseEntity<List<VacationResponseDTO>> getAllRequests(
            @RequestParam(required = false) VacationStatus status) {
        return ResponseEntity.ok(adminService.getAllRequests(status));
    }

    /**
     * Provides a summary of an employee's profile, including total and remaining days.
     */
    @GetMapping("/employees/{employeeId}/overview")
    public ResponseEntity<EmployeeOverviewResponseDTO> getEmployeeOverview(@PathVariable UUID employeeId) {
        return ResponseEntity.ok(adminService.getEmployeeOverview(employeeId));
    }

    /**
     * Identifies overlapping vacation requests to help managers maintain minimum staffing levels.
     * @param year Optional year filter (defaults to current year)
     */
    @GetMapping("/overlaps")
    public ResponseEntity<List<OverlapResponseDTO>> getOverlaps(@RequestParam(required = false) Integer year) {
        int targetYear = (year != null) ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(adminService.getOverlaps(targetYear));
    }

    /**
     * Approve or Reject a specific vacation request.
     * @param requestId The ID of the request to resolve
     * @param decision Contains the new status and optional manager comments
     * @param jwt The authenticated manager's token
     */
    @PostMapping("/requests/{requestId}/decision")
    public ResponseEntity<VacationResponseDTO> processDecision(
            @PathVariable UUID requestId,
            @RequestBody DecisionRequestDTO decision,
            @AuthenticationPrincipal Jwt jwt) {

        UUID managerId = subjectId(jwt);
        // Note: adminService.processDecision should ideally return a DTO
        return ResponseEntity.ok(adminService.processDecision(requestId, managerId, decision));
    }

    @GetMapping("/overlaps/download")
    public ResponseEntity<Resource> downloadOverlapsCsv(@RequestParam(required = false) Integer year) {
        int targetYear = (year != null) ? year : LocalDate.now().getYear();
        String csvData = adminService.generateOverlapsCsv(targetYear);
        byte[] csvBytes = csvData.getBytes(StandardCharsets.UTF_8);
        ByteArrayResource resource = new ByteArrayResource(csvBytes);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=vacation_overlaps.csv")
                .contentLength(csvBytes.length)
                .body(resource);
    }
}