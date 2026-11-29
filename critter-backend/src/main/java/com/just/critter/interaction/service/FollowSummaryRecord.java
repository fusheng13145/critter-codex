package com.just.critter.interaction.service;

import java.time.LocalDateTime;

/** 我的关注列表项：带目标摘要（动物名/编号或项目名称/编号）。 */
public record FollowSummaryRecord(long id, String bizType, String bizId, String targetName,
                                  LocalDateTime createdAt) {
}
