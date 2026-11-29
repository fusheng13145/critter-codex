package com.just.critter.adopt.service;

import java.time.LocalDateTime;
import java.util.List;

public record RequestView(
        long id,
        String requestNo,
        String animalCode,
        String animalName,
        long applicantId,
        String applicantName,
        boolean guardianConsent,
        String housingNote,
        String contact,
        String status,
        String statusLabel,
        String auditReason,
        LocalDateTime decidedAt,
        LocalDateTime adoptedAt,
        LocalDateTime createdAt,
        List<RevisitView> revisits) {
}
