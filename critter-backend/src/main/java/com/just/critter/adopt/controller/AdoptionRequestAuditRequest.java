package com.just.critter.adopt.controller;

import jakarta.validation.constraints.NotNull;

/**
 * PUT /adoption-requests/{no}/audit 请求体。
 */
public record AdoptionRequestAuditRequest(
        @NotNull Boolean approve,
        String reason) {
}
