package com.just.critter.domain.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 某志愿任务的报名人明细行（管理员考勤处置用）。
 */
@Data
public class SignupDetailRow {

    private Long id;
    private Long userId;
    private String userNo;
    private String nickname;
    private LocalDateTime signedAt;
    private LocalDateTime checkinAt;
    private BigDecimal hours;
    private Boolean absent;
}
