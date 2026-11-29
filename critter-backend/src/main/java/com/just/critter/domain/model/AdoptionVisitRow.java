package com.just.critter.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdoptionVisitRow {
    private Long id;
    private Long adoptionId;
    private Long userId;
    private String animalCode;
    private LocalDateTime plannedAt;
    private String note;
    private String status;
    private Long reviewerId;
    private String reviewerName;
    private String reviewNote;
    private LocalDateTime createdAt;
}
