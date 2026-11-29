package com.just.critter.adopt.service;

import java.time.LocalDateTime;

public record AdoptionVisitWrite(
        long adoptionId,
        long userId,
        String animalCode,
        LocalDateTime plannedAt,
        String note,
        LocalDateTime createdAt) {
}
