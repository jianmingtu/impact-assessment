package com.example.vacation.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateVacationRequestDTO {

    @NotNull(message = "Start date is required")
    @FutureOrPresent(message = "Vacation cannot start in the past")
    private LocalDate vacationStartDate;

    @NotNull(message = "End date is required")
    private LocalDate vacationEndDate;

    private String comment;

}