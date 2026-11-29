package com.just.critter.message.service;

import java.util.Locale;

/**
 * 站内消息类型：认养到期、募捐进度、工单进展、审批结果、健康提醒、关注更新、离世通知。
 */
public enum MessageType {

    ADOPTION_EXPIRY,
    DONATION_PROGRESS,
    ORDER_PROGRESS,
    APPROVAL_RESULT,
    HEALTH_REMINDER,
    FOLLOW_UPDATE,
    ANIMAL_DECEASED;

    public static MessageType parse(String value) {
        return MessageType.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
