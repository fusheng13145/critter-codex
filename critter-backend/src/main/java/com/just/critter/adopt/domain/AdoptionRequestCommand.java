package com.just.critter.adopt.domain;

/**
 * 离校领养申请提交命令。
 */
public record AdoptionRequestCommand(
        String animalCode,
        boolean guardianConsent,
        String housingNote,
        String contact) {
}
