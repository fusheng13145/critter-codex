package com.just.critter.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdoptionRevisitRow {
    private Long id;
    private Long requestId;
    private Integer round;
    private LocalDateTime visitedAt;
    private String resultNote;
    private Long reporterId;
    private String reporterName;
    private LocalDateTime createdAt;
}
