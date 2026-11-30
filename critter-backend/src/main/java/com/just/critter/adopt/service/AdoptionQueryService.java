package com.just.critter.adopt.service;

import com.just.critter.adopt.domain.AdoptionStatus;
import com.just.critter.adopt.domain.VisitStatus;
import com.just.critter.adopt.repository.AdoptionRepository;
import com.just.critter.adopt.repository.AdoptionVisitRepository;
import com.just.critter.support.api.PageQuery;
import com.just.critter.support.api.PageResult;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdoptionQueryService {

    private final AdoptionRepository adoptions;
    private final AdoptionVisitRepository visits;

    public AdoptionQueryService(AdoptionRepository adoptions, AdoptionVisitRepository visits) {
        this.adoptions = adoptions;
        this.visits = visits;
    }

    public PageResult<AdoptionSummary> list(String status, PageQuery query) {
        return page(null, status, query);
    }

    public PageResult<AdoptionSummary> mine(long userId, String status, PageQuery query) {
        return page(userId, status, query);
    }

    public AdoptionDetail detail(String adoptionNo, long requesterId, boolean admin) {
        AdoptionDetailRecord record = require(adoptionNo);
        if (!admin && record.userId() != requesterId) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, Map.of("adoptionNo", adoptionNo));
        }
        List<AdoptionPaymentRecord> payments = adoptions.findPayments(record.id());
        List<AdoptionVisitRecord> visitRecords = visits.findByAdoption(record.id());
        return new AdoptionDetail(
                record.adoptionNo(),
                record.userId(),
                record.userName(),
                record.animalCode(),
                record.animalName(),
                record.planName(),
                record.amount(),
                record.period(),
                record.status(),
                admin ? record.contact() : mask(record.contact()),
                record.auditReason(),
                record.startDate(),
                record.endDate(),
                record.certificateNo(),
                record.payDeadline(),
                record.createdAt(),
                payments,
                buildTimeline(record, payments, visitRecords));
    }

    public CertificateView certificate(String adoptionNo, long requesterId, boolean admin) {
        AdoptionDetailRecord record = require(adoptionNo);
        if (!admin && record.userId() != requesterId) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, Map.of("adoptionNo", adoptionNo));
        }
        if (record.certificateNo() == null || record.startDate() == null || record.endDate() == null
                || (record.status() != AdoptionStatus.ACTIVE
                && record.status() != AdoptionStatus.TERMINATED)) {
            throw new BusinessException(ErrorCode.PAYMENT_UNVERIFIED,
                    Map.of("adoptionNo", adoptionNo, "status", record.status().name()));
        }
        return new CertificateView(record.adoptionNo(), record.certificateNo(), record.userName(),
                record.animalCode(), record.animalName(), record.planName(),
                record.startDate(), record.endDate());
    }

    private PageResult<AdoptionSummary> page(Long userId, String status, PageQuery query) {
        PageQuery safe = query.normalized();
        String normalizedStatus = normalizeStatus(status);
        long total = adoptions.count(userId, normalizedStatus);
        if (total == 0) {
            return PageResult.of(java.util.List.of(), safe.getPage(), safe.getSize(), 0);
        }
        var list = adoptions.findPage(userId, normalizedStatus, safe.offset(), safe.getSize())
                .stream()
                .map(record -> new AdoptionSummary(
                        record.adoptionNo(), record.userId(), record.userName(),
                        record.animalCode(), record.animalName(), record.planName(),
                        record.amount(), record.period(), record.status(), mask(record.contact()),
                        record.startDate(), record.endDate(), record.certificateNo(),
                        record.createdAt()))
                .toList();
        return PageResult.of(list, safe.getPage(), safe.getSize(), total);
    }

    private AdoptionDetailRecord require(String adoptionNo) {
        return adoptions.findDetail(adoptionNo)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RECORD_NOT_FOUND, Map.of("adoptionNo", adoptionNo)));
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return AdoptionStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.ENUM_INVALID, Map.of("field", "status"));
        }
    }

    private List<AdoptionTimelineEvent> buildTimeline(AdoptionDetailRecord record,
                                                      List<AdoptionPaymentRecord> payments,
                                                      List<AdoptionVisitRecord> visits) {
        List<AdoptionTimelineEvent> events = new ArrayList<>();
        if (record.createdAt() != null) {
            events.add(new AdoptionTimelineEvent("RELATION_CREATED", "认养关系建立",
                    record.createdAt(), "认养方案：" + safe(record.planName())));
        }
        if (record.certificateNo() != null) {
            LocalDateTime certifiedAt = record.payDeadline() != null
                    ? record.payDeadline() : record.createdAt();
            events.add(new AdoptionTimelineEvent("CERTIFIED", "电子证书已生成",
                    certifiedAt, "认养证书编号：" + record.certificateNo()));
        }
        for (AdoptionPaymentRecord payment : payments) {
            LocalDateTime at = payment.verifiedAt() != null ? payment.verifiedAt() : payment.paidAt();
            events.add(new AdoptionTimelineEvent("PAYMENT", "缴费入账", at,
                    "¥" + toYuan(payment.paidAmount()) + " · " + safe(payment.note())));
        }
        for (AdoptionVisitRecord visit : visits) {
            String planned = visit.plannedAt() == null ? "待定" : visit.plannedAt().toLocalDate().toString();
            events.add(new AdoptionTimelineEvent("VISIT", "探视预约", visit.createdAt(),
                    "计划探视：" + planned + " · " + visitStatusLabel(visit.status())));
        }
        events.sort(Comparator.comparing(AdoptionTimelineEvent::occurredAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return events;
    }

    private String toYuan(int cents) {
        return BigDecimal.valueOf(cents)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private String visitStatusLabel(VisitStatus status) {
        if (status == null) {
            return "待审核";
        }
        return switch (status) {
            case PENDING -> "待审核";
            case APPROVED -> "已通过";
            case REJECTED -> "已驳回";
            case COMPLETED -> "已完成";
            case CANCELED -> "已取消";
        };
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String mask(String contact) {
        if (contact == null || contact.isBlank()) {
            return contact;
        }
        String value = contact.trim();
        if (value.length() <= 4) {
            return "****";
        }
        if (value.length() <= 7) {
            return value.charAt(0) + "****" + value.substring(value.length() - 2);
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }
}
