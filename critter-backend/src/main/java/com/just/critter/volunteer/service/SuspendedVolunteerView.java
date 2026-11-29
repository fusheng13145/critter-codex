package com.just.critter.volunteer.service;

import java.time.LocalDateTime;

/** 被暂停接单志愿者的管理员视图。 */
public record SuspendedVolunteerView(
        long userId,
        String userNo,
        String nickname,
        int totalHours,
        LocalDateTime updatedAt) {
}
