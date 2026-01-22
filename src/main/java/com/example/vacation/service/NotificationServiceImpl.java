package com.example.vacation.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class NotificationServiceImpl implements NotificationService {
    @Override
    public void sendStatusUpdate(UUID requestId, String status, String comment) {
        String message = String.format(
                "✉️ [NOTIFICATION] To: %s | Status: %s | Comment: %s",
                requestId, status, (comment == null || comment.isEmpty() ? "None" : comment)
        );

        log.info(message);
    }
}
