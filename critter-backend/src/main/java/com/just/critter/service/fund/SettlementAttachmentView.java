package com.just.critter.service.fund;

/**
 * 结项公示附件：fileId 用于取二进制，name 用于公开展示。
 * 历史数据里附件只有 fileId 时，name 回退为 fileId。
 */
public record SettlementAttachmentView(String fileId, String name) {
}
