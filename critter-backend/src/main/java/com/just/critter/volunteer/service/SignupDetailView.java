package com.just.critter.volunteer.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 报名人明细视图：供管理员查看任务报名情况并标记缺勤。
 */
public record SignupDetailView(
        Long signupId,
        Long userId,
        String userNo,
        String nickname,
        LocalDateTime signedAt,
        LocalDateTime checkinAt,
        BigDecimal hours,
        boolean absent,
        boolean checkedIn) {
}
