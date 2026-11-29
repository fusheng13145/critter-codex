package com.just.critter.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * adoption_visit 表映射：认养人探视预约。
 */
@Data
@TableName("adoption_visit")
public class AdoptionVisitEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long adoptionId;
    private Long userId;
    private String animalCode;
    private LocalDateTime plannedAt;
    private String note;
    private String status;
    private Long reviewerId;
    private LocalDateTime reviewedAt;
    private String reviewNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
}
