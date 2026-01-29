package com.example.vacation.service;

import com.example.vacation.model.VacationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class NotificationServiceImpl implements NotificationService {
    @Override
    public void sendStatusUpdate(VacationRequest request, String status) {
        String employeeName = (request.getEmployee() != null)
                ? request.getEmployee().getName()
                : "Unknown Employee";

        String comment = (request.getComment() == null || request.getComment().isBlank())
                ? "No additional feedback provided."
                : request.getComment();

        String message = String.format(
                "✉️ [NOTIFICATION] To: Author: %s | request Id: %s | Status: %s | Comment: %s",
                employeeName, request.getId(), status, comment
        );

        log.info(message);
    }
}
