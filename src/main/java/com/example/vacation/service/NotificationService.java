package com.example.vacation.service;

import java.util.UUID;

public interface NotificationService {
    void sendStatusUpdate(UUID requestId, String status, String comment);
}
