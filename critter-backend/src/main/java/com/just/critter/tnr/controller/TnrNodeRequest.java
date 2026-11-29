package com.just.critter.tnr.controller;

import com.just.critter.tnr.service.TnrNodeCommand;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 推进 TNR 节点请求。stage 只能是当前节点的下一节点。
 * 手术节点（SURGERY）填写术式、医院、耳标与观察期。
 */
public record TnrNodeRequest(
        String stage,
        Long handlerId,
        OffsetDateTime occurredAt,
        String note,
        List<String> fileIds,
        String procedure,
        String hospital,
        String earTag,
        LocalDate observationUntil) {

    public TnrNodeCommand toCommand() {
        return new TnrNodeCommand(stage, handlerId, occurredAt, note, fileIds,
                procedure, hospital, earTag, observationUntil);
    }
}
