package com.just.critter.interaction.service;

import java.time.LocalDateTime;

/** 我的关注列表视图（GET /follows）。 */
public record FollowSummaryView(long followId, String bizType, String bizId, String targetName,
                                LocalDateTime createdAt) {
}
