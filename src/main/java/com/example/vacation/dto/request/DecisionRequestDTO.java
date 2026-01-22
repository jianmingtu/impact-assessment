package com.example.vacation.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * DTO for manager decisions on vacation requests.
 */
public class DecisionRequestDTO {

    @NotBlank(message = "Action is required")
    @Pattern(regexp = "^(?i)(approve|reject)$", message = "Action must be either 'approve' or 'reject'")
    private String action;

    // Constructors
    public DecisionRequestDTO() {}

    public DecisionRequestDTO(String action) {
        this.action = action;
    }

    // Getter and Setter
    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }
}