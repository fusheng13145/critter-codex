package com.just.critter.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 账号禁用申诉（接口设计 §6.1 第 14 项，公开接口）。 */
public final class AppealDtos {

    private AppealDtos() {
    }

    public record AppealRequest(
            @NotBlank(message = "请输入学号或工号") String userNo,
            @NotBlank(message = "请填写申诉理由") @Size(min = 5, max = 500, message = "申诉理由需在 5—500 字之间") String reason,
            @Size(max = 64, message = "联系方式过长") String contact) {
    }

    public record AppealResponse(long id, String userNo, String status, String statusLabel,
                                 String message, LocalDateTime createdAt) {
    }

    /** 后台申诉队列视图（系统管理员处置用）。 */
    public record AppealView(long id, String userNo, String reason, String contact, String status,
                            String statusLabel, String ip, LocalDateTime createdAt,
                            LocalDateTime handledAt, String handleNote) {
    }

    /** 后台处置申诉入参：decision=APPROVE 通过 / REJECTED 驳回。 */
    public record HandleAppealRequest(
            @NotBlank(message = "请选择处理结果") String decision,
            @Size(max = 500, message = "处理意见过长") String note) {
    }
}
