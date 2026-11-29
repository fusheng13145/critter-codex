package com.just.critter.adopt.service;

import com.just.critter.adopt.domain.AdoptionStatus;
import com.just.critter.adopt.domain.VisitStatus;
import com.just.critter.adopt.repository.AdoptionRepository;
import com.just.critter.adopt.repository.AdoptionVisitRepository;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 探视预约应用服务。生效认养人可预约探望；关系终止/到期后新预约被拒（403），
 * 历史记录本人与管理员可见。审批仅动物管理员。
 */
@Service
public class AdoptionVisitService {

    private static final int MAX_NOTE_LENGTH = 255;

    private final AdoptionRepository adoptions;
    private final AdoptionVisitRepository visits;
    private final Clock clock;

    public AdoptionVisitService(AdoptionRepository adoptions, AdoptionVisitRepository visits, Clock clock) {
        this.adoptions = adoptions;
        this.visits = visits;
        this.clock = clock;
    }

    @Transactional
    public AdoptionVisitView create(String adoptionNo, long requesterId, LocalDateTime plannedAt, String note) {
        AdoptionDetailRecord detail = requireOwnerActive(adoptionNo, requesterId);
        if (plannedAt == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "探视时间必填");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (plannedAt.isBefore(now)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "探视时间不得早于当前时间");
        }
        String safeNote = truncate(note);
        AdoptionVisitRecord saved = visits.save(new AdoptionVisitWrite(
                detail.id(), requesterId, detail.animalCode(), plannedAt, safeNote, now));
        return toView(saved, adoptionNo);
    }

    public List<AdoptionVisitView> list(String adoptionNo, long requesterId, boolean admin) {
        AdoptionDetailRecord detail = requireViewer(adoptionNo, requesterId, admin);
        return visits.findByAdoption(detail.id()).stream()
                .map(record -> toView(record, adoptionNo)).toList();
    }

    @Transactional
    public void decide(String adoptionNo, long visitId, boolean approve, String reviewNote, long reviewerId) {
        AdoptionDetailRecord detail = requireViewer(adoptionNo, reviewerId, true);
        AdoptionVisitRecord visit = visits.findById(visitId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RECORD_NOT_FOUND, Map.of("visitId", visitId)));
        if (visit.adoptionId() != detail.id()) {
            throw new BusinessException(ErrorCode.RECORD_NOT_FOUND, Map.of("visitId", visitId));
        }
        VisitStatus target = approve ? VisitStatus.APPROVED : VisitStatus.REJECTED;
        LocalDateTime now = LocalDateTime.now(clock);
        int rows = visits.decide(visitId, target, reviewerId, truncate(reviewNote), now);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.AUDIT_CONFLICT, Map.of("visitId", visitId));
        }
    }

    private AdoptionDetailRecord requireOwnerActive(String adoptionNo, long requesterId) {
        AdoptionDetailRecord detail = adoptions.findDetail(adoptionNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.RECORD_NOT_FOUND, Map.of("adoptionNo", adoptionNo)));
        if (detail.userId() != requesterId) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, Map.of("adoptionNo", adoptionNo));
        }
        if (detail.status() != AdoptionStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.NO_PERMISSION,
                    Map.of("adoptionNo", adoptionNo, "status", detail.status().name()));
        }
        return detail;
    }

    private AdoptionDetailRecord requireViewer(String adoptionNo, long requesterId, boolean admin) {
        AdoptionDetailRecord detail = adoptions.findDetail(adoptionNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.RECORD_NOT_FOUND, Map.of("adoptionNo", adoptionNo)));
        if (!admin && detail.userId() != requesterId) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, Map.of("adoptionNo", adoptionNo));
        }
        return detail;
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        if (value.isEmpty()) {
            return null;
        }
        return value.length() > MAX_NOTE_LENGTH ? value.substring(0, MAX_NOTE_LENGTH) : value;
    }

    private AdoptionVisitView toView(AdoptionVisitRecord record, String adoptionNo) {
        return new AdoptionVisitView(
                record.id(),
                adoptionNo,
                record.animalCode(),
                record.plannedAt(),
                record.note(),
                record.status().name(),
                record.status().label(),
                record.reviewerName(),
                record.reviewNote(),
                record.createdAt());
    }
}
