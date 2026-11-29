package com.just.critter.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FollowSummaryRow {

    private Long id;
    private String bizType;
    private String bizId;
    private String targetName;
    private LocalDateTime createdAt;
}
