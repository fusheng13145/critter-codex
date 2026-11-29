package com.just.critter.adopt.controller;

import com.just.critter.config.AppConfig;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * POST /adoptions/{no}/visits 请求体。
 */
public record VisitCreateRequest(
        @NotNull OffsetDateTime plannedAt,
        String note) {

    public LocalDateTime plannedLocal() {
        return plannedAt.atZoneSameInstant(AppConfig.APP_ZONE).toLocalDateTime();
    }
}
