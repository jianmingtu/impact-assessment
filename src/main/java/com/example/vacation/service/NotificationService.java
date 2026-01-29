package com.example.vacation.service;

import com.example.vacation.model.VacationRequest;

import java.util.UUID;

public interface NotificationService {
    void sendStatusUpdate(VacationRequest request, String status);
}
