package com.just.critter.message.service;

/**
 * 当前账号五类消息的总条数（不区分已读），用于消息中心分类卡片。
 * 页头“未读 N 条”仍取 {@link MessageUnreadCount}。
 */
public record MessageCategoryCount(
        long adoptionExpiry,
        long donationProgress,
        long orderProgress,
        long approvalResult,
        long healthReminder) {
}
