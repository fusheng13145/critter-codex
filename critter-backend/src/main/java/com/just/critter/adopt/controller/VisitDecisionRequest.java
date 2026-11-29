package com.just.critter.adopt.controller;

import jakarta.validation.constraints.NotNull;

/**
 * PUT /adoptions/{no}/visits/{visitId}/decision 请求体。
 */
public record VisitDecisionRequest(
        @NotNull Boolean approve,
        String reviewNote) {
}
