package com.just.critter.domain.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class HoursDetailRow {

    private String taskNo;
    private String title;
    private LocalDateTime startAt;
    private BigDecimal hours;
}
