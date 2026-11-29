package com.just.critter.adopt.service;

import com.just.critter.adopt.domain.VisitStatus;

import java.time.LocalDateTime;

/**
 * 探视预约扁平记录。
 */
public record AdoptionVisitRecord(
        long id,
        long adoptionId,
        long userId,
        String animalCode,
        LocalDateTime plannedAt,
        String note,
        VisitStatus status,
        String reviewerName,
        String reviewNote,
        LocalDateTime createdAt) {
}
