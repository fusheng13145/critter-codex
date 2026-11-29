package com.just.critter.adopt.domain;

/**
 * 离校领养申请状态，与 ck_ar_status 保持一致。
 */
public enum RequestStatus {
    PENDING_AUDIT,
    APPROVED,
    REJECTED,
    ADOPTED;

    public String label() {
        return switch (this) {
            case PENDING_AUDIT -> "待审核";
            case APPROVED -> "已通过";
            case REJECTED -> "已驳回";
            case ADOPTED -> "已领养";
        };
    }
}
