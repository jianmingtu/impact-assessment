package com.example.vacation.repository;

import com.example.vacation.dto.VacationStatus;
import com.example.vacation.model.VacationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface VacationRepository extends JpaRepository<VacationRequest, UUID> {

    /**
     * Finds all requests submitted by a specific worker.
     */
    List<VacationRequest> findByEmployeeId(UUID authorId);

    /**
     * Finds requests by a specific worker filtered by their current status.
     * Used for GET /api/v1/worker/requests?status=...
     */
    List<VacationRequest> findByEmployeeIdAndStatus(UUID authorId, VacationStatus status);

    /**
     * Finds all requests in the system with a specific status.
     * Used by managers to see all 'PENDING' requests.
     */
    List<VacationRequest> findAllByStatus(VacationStatus status);

    /**
     * Finds all requests that are either PENDING or APPROVED.
     * Essential for calculating staffing overlaps and remaining balances.
     */
    List<VacationRequest> findAllByStatusIn(List<VacationStatus> statuses);

    // FIX: Change 'v.authorId' to 'v.employee.id' in the JPQL query
    @Query("SELECT v FROM VacationRequest v WHERE v.employee.id = :authorId " +
            "AND v.status != 'REJECTED' " +
            "AND (:start <= v.vacationEndDate AND :end >= v.vacationStartDate)")
    List<VacationRequest> findOverlappingRequests(
            @Param("authorId") UUID authorId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);
}