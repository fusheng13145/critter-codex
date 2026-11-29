package com.just.critter.adopt.service;

import java.time.LocalDateTime;

public record RevisitView(
        long id,
        long requestId,
        int round,
        LocalDateTime visitedAt,
        String resultNote,
        long reporterId,
        String reporterName,
        LocalDateTime createdAt) {
}
