package com.just.critter.adopt.controller;

import com.just.critter.config.AppConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * POST /adoption-requests/{no}/revisit 请求体。
 */
public record AdoptionRevisitRequest(
        @NotNull OffsetDateTime visitedAt,
        @NotBlank String note) {

    public LocalDateTime visitedLocal() {
        return visitedAt.atZoneSameInstant(AppConfig.APP_ZONE).toLocalDateTime();
    }
}
