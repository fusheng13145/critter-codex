package com.just.critter.adopt.controller;

import com.just.critter.adopt.domain.AdoptionRequestCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * POST /adoption-requests 请求体。
 */
public record AdoptionRequestSubmitRequest(
        @NotBlank String animalCode,
        @NotNull Boolean guardianConsent,
        @NotBlank String housingNote,
        @NotBlank String contact) {

    public AdoptionRequestCommand toCommand() {
        return new AdoptionRequestCommand(
                animalCode, Boolean.TRUE.equals(guardianConsent), housingNote, contact);
    }
}
