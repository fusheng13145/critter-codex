package com.just.critter.adopt.domain;

/**
 * 探视预约状态，与 ck_av_status 保持一致。
 */
public enum VisitStatus {
    PENDING,
    APPROVED,
    REJECTED,
    COMPLETED,
    CANCELED;

    public String label() {
        return switch (this) {
            case PENDING -> "待审批";
            case APPROVED -> "已通过";
            case REJECTED -> "已拒绝";
            case COMPLETED -> "已完成";
            case CANCELED -> "已取消";
        };
    }
}
