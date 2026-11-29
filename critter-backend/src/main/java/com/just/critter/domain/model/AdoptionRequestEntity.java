package com.just.critter.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * adoption_request 表映射：离校领养申请。
 */
@Data
@TableName("adoption_request")
public class AdoptionRequestEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String requestNo;
    private Long animalId;
    private String animalCode;
    private Long applicantId;
    private Integer guardianConsent;
    private String housingNote;
    private String contact;
    private String status;
    private Long auditorId;
    private String auditReason;
    private LocalDateTime decidedAt;
    private LocalDateTime adoptedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
}
