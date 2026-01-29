package com.example.vacation.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.vacation.dto.VacationStatus;
import com.example.vacation.dto.response.RemainingDaysResponseDTO;
import com.example.vacation.model.Employee;
import com.example.vacation.model.VacationRequest;
import com.example.vacation.repository.EmployeeRepository;
import com.example.vacation.repository.VacationRepository;
import com.example.vacation.service.VacationServiceImpl;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Integration tests for the Vacation API Endpoints.
 * * Verifies the Security Filter Chain, Role-Based Access Control (RBAC),
 * and the interaction between the Controller and Service layers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional // Ensures each test starts with a clean database state by rolling back changes
class IntegrationTest {

    private static final @NotNull String ROLE_WORKER = "ROLE_WORKER";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmployeeRepository employeeRepository; // Used for real DB state setup

    @Autowired
    private VacationRepository vacationRepository; // Used for real DB state setup

    @MockitoBean
    private VacationServiceImpl vacationService; // Mocked to isolate web layer from business logic

    /**
     * Requirement: Authentication check.
     * Logic: Ensure that a request without a 'Bearer' token is intercepted
     * by the Resource Server and rejected with 401 Unauthorized.
     */
    @Test
    @DisplayName("Should return 401 when no JWT token is present")
    void testUnauthorized() throws Exception {
        mockMvc.perform(get("/worker/remaining-days"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Requirement: Role-Based Authorization.
     * Logic: Use .with(jwt()) to simulate a valid token.
     * We assign ROLE_WORKER and try to hit an /admin endpoint.
     * Expect 403 Forbidden because the user is authenticated but not authorized for this path.
     */
    @Test
    @DisplayName("Should return 403 when Worker attempts to access Manager-only overlaps")
    void testForbiddenWorkerOnAdminPath() throws Exception {
        mockMvc.perform(get("/admin/overlaps")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_WORKER"))
                                .jwt(j -> j.subject(UUID.randomUUID().toString()))))
                .andExpect(status().isForbidden());
    }

    /**
     * Requirement: Worker Data Isolation.
     * Logic: Extract the 'sub' claim (Employee ID) from the token.
     * This test confirms that our Controller correctly parses the JWT 'sub'
     * and passes it to the service to retrieve data for THAT specific worker.
     */
    // TODO:  like the test, testManagerCanAccessAdminEndpoints, I should not @MockitoBean vacationService here, but @Autowired vacationRepository and EmployeeRepository
    //        and seed data into H2 using them, to make this a full end-to-end integration test.
    @Test
    @DisplayName("Should return 200 and data for authenticated Worker")
    void testWorkerCanAccessOwnBalance() throws Exception {
        String workerId = UUID.randomUUID().toString();

        // Stubbing: Return a sample response when the service is called with the workerId from the JWT
        when(vacationService.getRemainingDays(eq(UUID.fromString(workerId)), anyInt()))
                .thenReturn(new RemainingDaysResponseDTO(UUID.fromString(workerId), 2026, 30, 5, 25));

        mockMvc.perform(get("/worker/remaining-days")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_WORKER"))
                                .jwt(j -> j.subject(workerId))))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remaining").value(25))
                .andExpect(jsonPath("$.employeeId").value(workerId));
    }

    /**
     * Requirement: Admin/Manager Overlap Detection.
     * Logic: First, we persist a real VacationRequest to the H2 database.
     * Then, we simulate a Manager role to ensure the overlap detection endpoint
     * can successfully process existing records.
     */
    @Test
    @DisplayName("Should return 200 when Manager accesses admin endpoints with valid data")
    void testManagerCanAccessAdminEndpoints() throws Exception {
        // Data Setup: Create a request to ensure the repository isn't empty
        VacationRequest req = new VacationRequest();
         Employee worker = Employee.builder()
                .name("Test Worker")
                .role("ROLE_WORKER")
                .totalVacationDaysPerYear(30)
                .build();

        Employee savedWorker = employeeRepository.save(worker);

        req.setEmployee(worker);
        req.setVacationStartDate(LocalDate.now());
        req.setVacationEndDate(LocalDate.now().plusDays(5));
        req.setRequestCreatedAt(OffsetDateTime.now().toInstant());
        req.setStatus(VacationStatus.PENDING);

        vacationRepository.save(req);

        // Execute: Hit the admin overlap endpoint with ROLE_MANAGER
        mockMvc.perform(get("/admin/overlaps")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGER"))))
                .andExpect(status().isOk());
    }
}