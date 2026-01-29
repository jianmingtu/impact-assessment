package com.example.vacation.service;

import com.example.vacation.dto.*;
import com.example.vacation.dto.request.DecisionRequestDTO;
import com.example.vacation.dto.response.EmployeeOverviewResponseDTO;
import com.example.vacation.dto.response.OverlapResponseDTO;
import com.example.vacation.dto.response.RemainingDaysResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.exception.ResourceNotFoundException;
import com.example.vacation.exception.StaffingViolationException;
import com.example.vacation.model.*;
import com.example.vacation.repository.EmployeeRepository;
import com.example.vacation.repository.VacationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of AdminService handling management-level operations.
 * Key responsibilities include staffing validation and conflict detection.
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    // No @Autowired needed; Lombok generates the constructor
    // and Spring uses it automatically.
    private final VacationRepository vacationRepository;
    private final EmployeeRepository employeeRepository;
    private final VacationServiceImpl vacationService;
    private final NotificationService notificationService; // Inject the interface

    // Injected from application.properties to ensure a minimum workforce is present
    @Value("${app.staffing.min-employees-on-site:2}")
    private int minEmployeesOnSite;

    /**
     * Retrieves all vacation requests, optionally filtered by status (PENDING, APPROVED, REJECTED).
     */
    public List<VacationResponseDTO> getAllRequests(VacationStatus status) {
        List<VacationRequest> requests = (status != null)
                ? vacationRepository.findAllByStatus(status)
                : vacationRepository.findAll();

        return requests.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Aggregates employee profile data, current vacation balance, and historical requests.
     */
    public EmployeeOverviewResponseDTO getEmployeeOverview(UUID employeeId) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        List<VacationRequest> allRequests = vacationRepository.findByEmployeeId(employeeId);
        RemainingDaysResponseDTO balance = vacationService.getRemainingDays(employeeId, LocalDate.now().getYear());

        List<VacationRequest> pending = allRequests.stream()
                .filter(r -> r.getStatus() == VacationStatus.PENDING).toList();
        List<VacationRequest> approved = allRequests.stream()
                .filter(r -> r.getStatus() == VacationStatus.APPROVED).toList();

        return new EmployeeOverviewResponseDTO(
                emp.getId(), emp.getName(), emp.getTotalVacationDaysPerYear(),
                balance.getTakenApproved(),
                pending.stream().map(this::mapToResponse).toList(),
                approved.stream().map(this::mapToResponse).toList()
        );
    }

    /**
     * Handles the approval/rejection of a request.
     * Transactional ensures that status updates and resolution timestamps are atomic.
     */
    @Transactional
    public VacationResponseDTO processDecision(UUID requestId, UUID managerId, DecisionRequestDTO decision) {
        VacationRequest request = vacationRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacation request not found"));

        if ("reject".equalsIgnoreCase(decision.getAction())) {
            return finalizeDecision(request, managerId, VacationStatus.REJECTED);
        }

        // Business Rule: Before approving, verify that enough staff remains on-site
        validateStaffingRule(request);

        // Notify the employee
        notificationService.sendStatusUpdate(
                request,
                decision.getAction()
        );

        return finalizeDecision(request, managerId, VacationStatus.APPROVED);
    }

    /**
     * Logic: Daily Absence Counting.
     * Iterates through every day of the requested period.
     * Checks if the total number of approved absences + this new request
     * would leave fewer than 'minEmployeesOnSite' available.
     */
    private void validateStaffingRule(VacationRequest request) {
        long totalEmployees = employeeRepository.count();
        long maxAllowedAbsences = totalEmployees - minEmployeesOnSite;

        List<VacationRequest> approvedRequests = vacationRepository.findAllByStatus(VacationStatus.APPROVED);
        List<String> violations = new ArrayList<>();

        for (LocalDate date = request.getVacationStartDate();
             !date.isAfter(request.getVacationEndDate());
             date = date.plusDays(1)) {

            final LocalDate currentDate = date;
            long absentCount = approvedRequests.stream()
                    .filter(r -> !currentDate.isBefore(r.getVacationStartDate()) && !currentDate.isAfter(r.getVacationEndDate()))
                    .count();

            // If including this request exceeds the absence quota, it's a violation
            if (absentCount + 1 > maxAllowedAbsences) {
                violations.add(String.format("%s (Absent: %d, Allowed: %d)",
                        currentDate, absentCount + 1, maxAllowedAbsences));
            }
        }

        if (!violations.isEmpty()) {
            throw new StaffingViolationException("Cannot approve. Staffing limit reached on: " + String.join(", ", violations));
        }
    }

    private VacationResponseDTO finalizeDecision(VacationRequest request, UUID managerId, VacationStatus status) {
        request.setStatus(status);
        request.setResolvedBy(managerId);
        request.setResolvedAt(Instant.now());
        return mapToResponse(vacationRepository.save(request));
    }

    /**
     * Logic: Overlap Heat Map.
     * Maps each date of the year to a list of vacation requests active on that day.
     * Only returns entries where more than one request exists for a single date.
     */
    public List<OverlapResponseDTO> getOverlaps(int year) {
        // We only care about PENDING or APPROVED requests for overlap detection
        List<VacationRequest> activeRequests = vacationRepository.findAllByStatusIn(
                List.of(VacationStatus.PENDING, VacationStatus.APPROVED));

        Map<LocalDate, List<VacationRequest>> dateMap = new HashMap<>();

        for (VacationRequest req : activeRequests) {
            if (req.getVacationStartDate().getYear() != year) continue;

            // Explode the date range into individual days and add to map
            for (LocalDate date = req.getVacationStartDate(); !date.isAfter(req.getVacationEndDate()); date = date.plusDays(1)) {
                dateMap.computeIfAbsent(date, k -> new ArrayList<>()).add(req);
            }
        }

        return dateMap.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1) // Identify days with conflicts
                .map(entry -> new OverlapResponseDTO(
                        entry.getKey(),
                        entry.getValue().stream().map(r -> new OverlapResponseDTO.RequestSummary(
                                r.getId(), r.getEmployee().getId(), r.getEmployee().getName(), r.getVacationStartDate(), r.getVacationEndDate()
                        )).toList(),
                        entry.getValue().size()
                ))
                .sorted(Comparator.comparing(OverlapResponseDTO::date))
                .toList();
    }

    public String generateOverlapsCsv(int year) {
        List<OverlapResponseDTO> overlaps = getOverlaps(year);

        // 1. Pre-fetch or assume a way to get names from IDs
        // If your service has a name lookup map: Map<UUID, String> employeeNames

        StringBuilder csvContent = new StringBuilder();
        csvContent.append("Date,Overlap_Count,Employee_IDs\n");

        for (OverlapResponseDTO overlap : overlaps) {
            // Format date properly (e.g., 2026-01-18)
            String formattedDate = overlap.date().toString();

            // Extract the employee IDs from the RequestSummary objects
            String employeeIdList = overlap.requestsOnDate().stream()
                    .map(req -> req.employeeId().toString())
                    .collect(Collectors.joining("|"));

            csvContent.append(formattedDate).append(",")
                    .append(overlap.count()).append(",")
                    .append(employeeIdList)
                    .append("\n");
        }
        return csvContent.toString();
    }


    /**
     * Utility method to transform Entity model to DTO for API responses.
     */
    public VacationResponseDTO mapToResponse(VacationRequest entity) {
        return VacationResponseDTO.builder()
                .id(entity.getId())
                .authorId(entity.getEmployee().getId())
                .authorName(entity.getEmployee().getName())
                .status(entity.getStatus())
                .resolvedBy(entity.getResolvedBy())
                .requestCreatedAt(entity.getRequestCreatedAt())
                .resolvedAt(entity.getResolvedAt())
                .vacationStartDate(entity.getVacationStartDate())
                .vacationEndDate(entity.getVacationEndDate())
                .comment(entity.getComment())
                .build();
    }
}