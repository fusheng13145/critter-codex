package com.just.critter.adopt.repository;

import java.time.LocalDateTime;

public record AdoptionRequestWrite(
        String requestNo,
        long animalId,
        String animalCode,
        long applicantId,
        boolean guardianConsent,
        String housingNote,
        String contact,
        LocalDateTime createdAt) {
}
