package com.just.critter.adopt.service;

import java.time.LocalDateTime;

/**
 * 认养专属动态时间线事件：关系建立、承诺生效、缴费入账、探视预约等生命周期节点。
 * 由认养单、缴费流水与探视预约聚合而成，按时间倒序返回。
 */
public record AdoptionTimelineEvent(
        String type,
        String label,
        LocalDateTime occurredAt,
        String summary) {
}
