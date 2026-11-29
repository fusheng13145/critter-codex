package com.just.critter.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdoptionRequestRow {
    private Long id;
    private String requestNo;
    private Long animalId;
    private String animalCode;
    private String animalName;
    private Long applicantId;
    private String applicantName;
    private Integer guardianConsent;
    private String housingNote;
    private String contact;
    private String status;
    private String auditReason;
    private LocalDateTime decidedAt;
    private LocalDateTime adoptedAt;
    private LocalDateTime createdAt;
}
