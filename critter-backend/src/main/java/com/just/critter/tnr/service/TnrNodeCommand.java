package com.just.critter.tnr.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 推进 TNR 节点的输入。stage 必须是当前节点的下一节点。
 * 手术节点（SURGERY）携带术式、医院、耳标与观察期；其余节点留空。
 */
public record TnrNodeCommand(
        String stage,
        Long handlerId,
        OffsetDateTime occurredAt,
        String note,
        List<String> fileIds,
        String procedure,
        String hospital,
        String earTag,
        LocalDate observationUntil) {
}
