package com.example.consultation_service.dto;

import com.example.consultation_service.entity.AppointmentStatus;

// cancelReason : obligatoire seulement pour une annulation
public record StatusRequest(AppointmentStatus status, String cancelReason) {}