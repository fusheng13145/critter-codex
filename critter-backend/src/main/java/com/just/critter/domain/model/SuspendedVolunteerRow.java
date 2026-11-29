package com.just.critter.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SuspendedVolunteerRow {

    private Long userId;
    private String userNo;
    private String nickname;
    private Integer totalHours;
    private LocalDateTime updatedAt;
}
