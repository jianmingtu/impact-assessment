package com.example.vacation.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.vacation.dto.VacationStatus;
import com.example.vacation.dto.request.CreateVacationRequestDTO;
import com.example.vacation.dto.request.DecisionRequestDTO;
import com.example.vacation.dto.response.OverlapResponseDTO;
import com.example.vacation.dto.response.RemainingDaysResponseDTO;
import com.example.vacation.dto.response.VacationResponseDTO;
import com.example.vacation.exception.BadRequestException;
import com.example.vacation.exception.StaffingViolationException;
import com.example.vacation.model.Employee;
import com.example.vacation.model.VacationRequest;
import com.example.vacation.repository.EmployeeRepository;
import com.example.vacation.repository.VacationRepository;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.*;

/**
 * Business Logic Tests for the Vacation API.
 * This class validates the core constraints required by the assignment brief:
 * 1. Vacation balance calculation
 * 2. Allowance limits
 * 3. Daily overlap reporting
 * 4. Staffing rule enforcement (MIN_EMPLOYEES_ON_SITE)
 */
@ExtendWith(MockitoExtension.class)
class UnitTest {

    private static final String ROLE_WORKER = "ROLE_WORKER";
    @Mock private VacationRepository vacationRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private NotificationService notificationService;

    // We test the implementations directly to ensure business rules are isolated from the web layer
    @InjectMocks private AdminServiceImpl adminService;
    @InjectMocks private VacationServiceImpl vacationServiceImpl;

    private final UUID empId = UUID.randomUUID();

    /**
     * Requirement: Remaining-days calculation.
     * Logic: (Allowance) - (Sum of Approved Days for the specific year).
     */
    @Test
    void testRemainingDaysCalculation() {
        // Mock a worker with a 30-day allowance
        Employee emp = Employee.builder().id(empId).totalVacationDaysPerYear(30).build();

        // Mock 1 approved request spanning 5 days
        VacationRequest req = VacationRequest.builder()
                .vacationStartDate(LocalDate.of(2026, 1, 1))
                .vacationEndDate(LocalDate.of(2026, 1, 5))
                .status(VacationStatus.APPROVED).build();

        when(employeeRepository.findById(empId)).thenReturn(Optional.of(emp));
        when(vacationRepository.findByEmployeeIdAndStatus(empId, VacationStatus.APPROVED))
                .thenReturn(List.of(req));

        RemainingDaysResponseDTO result = vacationServiceImpl.getRemainingDays(empId, 2026);

        // Assert: 30 - 5 = 25 remaining
        assertEquals(5, result.getTakenApproved());
        assertEquals(25, result.getRemaining());
    }

    /**
     * Requirement: Request creation validation.
     * Logic: Prevent creation if the requested range causes the worker to exceed their
     * total yearly allowance (default 30).
     */
    @Test
    void testCreateRequestRejectsIfExceedsAllowance() {
        // Arrange: Employee has a very small allowance of 5 days
        Employee emp = Employee.builder().id(empId).totalVacationDaysPerYear(5).build();
        when(employeeRepository.findById(empId)).thenReturn(Optional.of(emp));
        when(vacationRepository.findByEmployeeIdAndStatus(any(), any())).thenReturn(Collections.emptyList());

        // Worker requests 10 days
        CreateVacationRequestDTO dto = new CreateVacationRequestDTO();
        dto.setVacationStartDate(LocalDate.of(2026, 1, 1));
        dto.setVacationEndDate(LocalDate.of(2026, 1, 10));

        when(vacationRepository.findOverlappingRequests(empId, dto.getVacationStartDate(), dto.getVacationEndDate()))
                .thenReturn(new ArrayList<>());

        // Assert: Service must throw BadRequestException because 10 > 5
        assertThrows(BadRequestException.class, () -> vacationServiceImpl.createRequest(empId, dto));
    }

    /**
     * Requirement: Overlap detection algorithm for managers.
     * Logic: Scan all pending/approved requests and return days where count > 1.
     */
    @Test
    void testOverlapDetection() {
        // Arrange: Two different employees requesting May 2nd
        VacationRequest r1 = VacationRequest.builder()
                .employee(Employee.builder()
                                .id(UUID.randomUUID())
                                .role(ROLE_WORKER)
                                .name("Test Employee")
                                .hiredAt(LocalDate.now())
                                .totalVacationDaysPerYear(33)
                                .build()
                )
                .vacationStartDate(LocalDate.of(2026, 5, 1))
                .vacationEndDate(LocalDate.of(2026, 5, 2)) // Ends May 2
                .status(VacationStatus.APPROVED).build();

        VacationRequest r2 = VacationRequest.builder()
                .employee(Employee.builder()
                        .id(UUID.randomUUID())
                        .role(ROLE_WORKER)
                        .name("Test Employee")
                        .hiredAt(LocalDate.now())
                        .totalVacationDaysPerYear(33)
                        .build()
                )
                .vacationStartDate(LocalDate.of(2026, 5, 2)) // Starts May 2
                .vacationEndDate(LocalDate.of(2026, 5, 3))
                .status(VacationStatus.PENDING).build();

        when(vacationRepository.findAllByStatusIn(any())).thenReturn(List.of(r1, r2));

        // Act
        List<OverlapResponseDTO> overlaps = adminService.getOverlaps(2026);

        // Assert: May 2nd should be detected as an overlap with 2 requests
        assertFalse(overlaps.isEmpty());
        assertEquals(LocalDate.of(2026, 5, 2), overlaps.get(0).date());
        assertEquals(2, overlaps.get(0).count());
    }

    /**
     * Requirement: Approval logic enforcing MIN_EMPLOYEES_ON_SITE (Allowed Case).
     * Rule: (Total Employees - Current Absent on Day) >= MIN_EMPLOYEES_ON_SITE
     */
    @Test
    void testProcessDecision_ApprovalAllowed() {
        // Arrange: Inject configurable property manually for testing
        ReflectionTestUtils.setField(adminService, "minEmployeesOnSite", 2);

        UUID requestId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();

        // 1-day request
        VacationRequest pendingRequest = VacationRequest.builder()
                .id(requestId)
                .vacationStartDate(LocalDate.of(2026, 6, 1))
                .vacationEndDate(LocalDate.of(2026, 6, 1))
                .status(VacationStatus.PENDING)
                .comment("Need this day off")
                .employee(Employee.builder()
                        .id(UUID.randomUUID())
                        .role(ROLE_WORKER)
                        .name("Test Employee")
                        .hiredAt(LocalDate.now())
                        .totalVacationDaysPerYear(33)
                        .build())
                .build();

        // Total 3 staff members. (3 total - 2 minRequired = 1 max allowed absence)
        when(employeeRepository.count()).thenReturn(3L);
        when(vacationRepository.findAllByStatus(VacationStatus.APPROVED)).thenReturn(Collections.emptyList());
        when(vacationRepository.findById(requestId)).thenReturn(Optional.of(pendingRequest));
        when(vacationRepository.save(any(VacationRequest.class))).thenAnswer(i -> i.getArguments()[0]);
        doNothing().when(notificationService).sendStatusUpdate(any(), any(), any());

        DecisionRequestDTO decision = new DecisionRequestDTO("approve");

        // Act: 0 existing absentees + 1 new = 1. 1 <= 1 allowed.
        VacationResponseDTO response = adminService.processDecision(requestId, managerId, decision);

        // Assert
        assertEquals(VacationStatus.APPROVED, response.getStatus());
        verify(vacationRepository, times(1)).save(any(VacationRequest.class));
    }

    /**
     * Requirement: Staffing rule enforcement (Disallowed Case).
     * Logic: Throw error if approval would leave too few employees on site.
     */
    @Test
    void testStaffingRuleDisallowsApproval() {
        // Arrange: 2 employees must stay
        ReflectionTestUtils.setField(adminService, "minEmployeesOnSite", 2);

        VacationRequest pending = VacationRequest.builder()
                .id(UUID.randomUUID())
                .vacationStartDate(LocalDate.of(2026, 6, 1))
                .vacationEndDate(LocalDate.of(2026, 6, 1)).build();

        // 3 employees total. Only 1 allowed to be off.
        when(employeeRepository.count()).thenReturn(3L);

        // There is ALREADY one person off on June 1st
        VacationRequest existing = VacationRequest.builder()
                .vacationStartDate(LocalDate.of(2026, 6, 1))
                .vacationEndDate(LocalDate.of(2026, 6, 1))
                .status(VacationStatus.APPROVED).build();

        when(vacationRepository.findById(any())).thenReturn(Optional.of(pending));
        when(vacationRepository.findAllByStatus(VacationStatus.APPROVED)).thenReturn(List.of(existing));

        DecisionRequestDTO decision = new DecisionRequestDTO("approve");

        // Assert: Should throw exception because approving a 2nd person would leave only 1 on site
        assertThrows(StaffingViolationException.class, () ->
                adminService.processDecision(pending.getId(), UUID.randomUUID(), decision));
    }
}