package com.example.vacation.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when approving a vacation request would violate the
 * MIN_EMPLOYEES_ON_SITE configuration.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class StaffingViolationException extends RuntimeException {

    public StaffingViolationException(String message) {
        super(message);
    }
}