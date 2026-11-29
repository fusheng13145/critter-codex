package com.just.critter.domain.model;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class VolunteerScheduleRow {
    private Long id;
    private Long userId;
    private LocalDate weekStart;
    private String slot;
    private String note;
    private LocalDateTime createdAt;
}
