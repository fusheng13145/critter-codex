package com.just.critter.service.archive;

import com.just.critter.domain.enums.HealthType;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 健康记录视图。reminderDue 对带计划日期的疫苗/用药记录计算：
 * 计划日期在三天内（含已逾期）为 true；overdue 表示计划日期已过且未执行，前端标红。
 */
public record HealthRecordView(
        Long id,
        HealthType type,
        String typeLabel,
        OffsetDateTime recordedAt,
        String result,
        LocalDate nextDate,
        boolean reminderDue,
        boolean overdue,
        Integer daysUntilNext,
        Long operatorId,
        OffsetDateTime createdAt) {
}
