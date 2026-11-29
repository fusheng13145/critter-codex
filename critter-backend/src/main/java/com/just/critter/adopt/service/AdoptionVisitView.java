package com.just.critter.adopt.service;

import java.time.LocalDateTime;

/**
 * 探视预约视图。
 */
public record AdoptionVisitView(
        long id,
        String adoptionNo,
        String animalCode,
        LocalDateTime plannedAt,
        String note,
        String status,
        String statusLabel,
        String reviewerName,
        String reviewNote,
        LocalDateTime createdAt) {
}
