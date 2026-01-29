package com.example.vacation.service;

import com.example.vacation.dto.request.CreateVacationRequestDTO;
import com.example.vacation.dto.response.RemainingDaysResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.dto.VacationStatus;
import com.example.vacation.exception.BadRequestException;
import com.example.vacation.exception.ForbiddenRequestException;
import com.example.vacation.exception.ResourceNotFoundException;
import com.example.vacation.model.*;
import com.example.vacation.repository.EmployeeRepository;
import com.example.vacation.repository.VacationRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.modelmapper.ModelMapper;

/**
 * Service implementation for managing worker-side vacation operations.
 * Handles the logic for balance calculations, request submission, and data security.
 */
@Service
@RequiredArgsConstructor
public class VacationServiceImpl implements VacationService {

    // No @Autowired needed; Lombok generates the constructor
    // and Spring uses it automatically.
    private final VacationRepository vacationRepository;
    private final EmployeeRepository employeeRepository;
    private final ModelMapper modelMapper;

    @Value("${app.staffing.min-employees-on-site:2}")
    private int minOnSite;

    /**
     * Calculates vacation balance for an employee in a specific year.
     * Sums up all 'APPROVED' requests to determine used vs. remaining days.
     */
    public RemainingDaysResponseDTO getRemainingDays(UUID employeeId, int year) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));

        // Aggregate total days from all approved requests for the target year
        long approvedDays = vacationRepository.findByEmployeeIdAndStatus(employeeId, VacationStatus.APPROVED)
                .stream()
                .filter(r -> r.getVacationStartDate().getYear() == year)
                .mapToLong(r -> ChronoUnit.DAYS.between(r.getVacationStartDate(), r.getVacationEndDate()) + 1)
                .sum();

        return new RemainingDaysResponseDTO(
                employeeId, year, emp.getTotalVacationDaysPerYear(),
                (int) approvedDays,
                (int) (emp.getTotalVacationDaysPerYear() - approvedDays)
        );
    }

    /**
     * Creates a new vacation request after performing several validations:
     * 1. Date chronological order.
     * 2. Self-overlap check (user cannot have two requests at the same time).
     * 3. Allowance check (user must have enough days left).
     */
    @Transactional
    public VacationResponseDTO createRequest(UUID workerId, CreateVacationRequestDTO dto) throws BadRequestException {
        // Validation 1: Restrict requests to a single year
        if (dto.getVacationStartDate().getYear()!=dto.getVacationEndDate().getYear()) {
            throw new BadRequestException("Vacation request must start and end within the same calendar year");
        }
        
        // Validation 2: Logic check for date sequence
        if (dto.getVacationStartDate().isAfter(dto.getVacationEndDate())) {
            throw new BadRequestException("Start date must be before or equal to end date");
        }

        // Validation 3: Check for existing PENDING/APPROVED requests for this user in the same range
        List<VacationRequest> overlapping = vacationRepository.findOverlappingRequests(
                workerId, dto.getVacationStartDate(), dto.getVacationEndDate());

        if (!overlapping.isEmpty()) {
            throw new BadRequestException("You already have a pending or approved request that overlaps with these dates.");
        }

        // Validation 4: Verify the user has sufficient vacation allowance remaining
        RemainingDaysResponseDTO balance = getRemainingDays(workerId, dto.getVacationStartDate().getYear());
        long requestedDays = ChronoUnit.DAYS.between(dto.getVacationStartDate(), dto.getVacationEndDate()) + 1;

        if (requestedDays > balance.getRemaining()) {
            throw new BadRequestException("Request exceeds yearly allowance. Requested: " + requestedDays + ", Remaining: " + balance.getRemaining());
        }

        Employee employee = employeeRepository.findById(workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        // Map DTO to Entity and persist
        VacationRequest request = VacationRequest.builder()
                .employee(employee)
                .vacationStartDate(dto.getVacationStartDate())
                .vacationEndDate(dto.getVacationEndDate())
                .comment(dto.getComment())
                .status(VacationStatus.PENDING)
                .requestCreatedAt(Instant.now())
                .build();

        return mapToResponse(vacationRepository.save(request));
    }

    /**
     * Returns a list of requests for the authenticated worker.
     * This ensures workers only see their own data.
     */
    public List<VacationResponseDTO> getRequestsByEmployee(UUID employeeId, VacationStatus status) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Employee not found");
        }

        List<VacationRequest> results = (status != null)
                ? vacationRepository.findByEmployeeIdAndStatus(employeeId, status)
                : vacationRepository.findByEmployeeId(employeeId);

        return results.stream().map(this::mapToResponse).toList();
    }

    /**
     * Security-focused retrieval of a single request.
     * Validates that the requesting 'employeeId' is the actual owner of the 'requestId'.
     */
    public VacationResponseDTO getRequestByIdAndEmployee(UUID requestId, UUID employeeId) throws BadRequestException {
        VacationRequest request = vacationRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacation request not found with ID: " + requestId));

        // Ownership validation: Prevent ID-guessing/traversal attacks
        if (!request.getEmployee().getId().equals(employeeId)) {
            throw new ForbiddenRequestException("Access Denied: You do not have permission to view this request.");
        }

        return mapToResponse(request);
    }

    /**
     * Converts the internal Entity to a Response DTO for the API layer.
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