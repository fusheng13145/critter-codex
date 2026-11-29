package com.just.critter.adopt.service;

import com.just.critter.adopt.domain.AdoptionRequestCommand;
import com.just.critter.adopt.domain.AdoptableAnimal;
import com.just.critter.adopt.domain.RequestStatus;
import com.just.critter.adopt.repository.AdoptableAnimalRepository;
import com.just.critter.adopt.repository.AdoptionRequestRepository;
import com.just.critter.adopt.repository.AdoptionRequestWrite;
import com.just.critter.domain.archive.SequencePort;
import com.just.critter.domain.enums.AnimalStatus;
import com.just.critter.domain.model.AdoptionRequestRow;
import com.just.critter.domain.model.AdoptionRevisitRow;
import com.just.critter.support.api.PageQuery;
import com.just.critter.support.api.PageResult;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 离校领养申请与回访应用服务。材料齐备才进入审核队列；审核通过后确认领养离校，
 * 离校后按 1~3 轮登记回访。
 */
@Service
public class AdoptionRequestService {

    private static final int MAX_HOUSING_NOTE = 500;
    private static final int MAX_REVISIT_ROUND = 3;
    private static final Set<AnimalStatus> ELIGIBLE = Set.of(
            AnimalStatus.ON_CAMPUS, AnimalStatus.TREATING, AnimalStatus.HOSPITALIZED, AnimalStatus.TO_RELEASE);
    private static final DateTimeFormatter NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AdoptableAnimalRepository animals;
    private final AdoptionRequestRepository requests;
    private final SequencePort sequences;
    private final Clock clock;

    public AdoptionRequestService(AdoptableAnimalRepository animals,
                                  AdoptionRequestRepository requests,
                                  SequencePort sequences,
                                  Clock clock) {
        this.animals = animals;
        this.requests = requests;
        this.sequences = sequences;
        this.clock = clock;
    }

    @Transactional
    public RequestView submit(AdoptionRequestCommand command, long userId) {
        validateMaterial(command);
        String code = command.animalCode().trim();
        AdoptableAnimal animal = animals.lockByCode(code)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RECORD_NOT_FOUND, Map.of("animalCode", code)));
        if (!ELIGIBLE.contains(animal.status())) {
            throw new BusinessException(ErrorCode.ANIMAL_NOT_ADOPTABLE,
                    Map.of("animalCode", code, "status", animal.status().name()));
        }
        if (requests.countOpenByAnimal(animal.id()) > 0) {
            throw new BusinessException(ErrorCode.ANIMAL_ALREADY_ADOPTED, Map.of("animalCode", code));
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String requestNo = nextNo(now.toLocalDate());
        requests.save(new AdoptionRequestWrite(requestNo, animal.id(), code, userId,
                command.guardianConsent(), trim(command.housingNote()), command.contact().trim(), now));
        return detail(requestNo, userId, false);
    }

    @Transactional
    public RequestView audit(String requestNo, boolean approve, String reason, long auditorId) {
        AdoptionRequestRow row = requireRow(requestNo);
        if (RequestStatus.valueOf(row.getStatus()) != RequestStatus.PENDING_AUDIT) {
            throw new BusinessException(ErrorCode.AUDIT_CONFLICT, Map.of("requestNo", requestNo));
        }
        String safeReason = trim(reason);
        if (!approve && (safeReason == null || safeReason.isBlank())) {
            throw new BusinessException(ErrorCode.CHANGE_REASON_REQUIRED);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        RequestStatus target = approve ? RequestStatus.APPROVED : RequestStatus.REJECTED;
        int rows = requests.audit(requestNo, target.name(), auditorId, safeReason, now);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.AUDIT_CONFLICT, Map.of("requestNo", requestNo));
        }
        return detail(requestNo, auditorId, true);
    }

    @Transactional
    public RequestView confirmAdopted(String requestNo, long operatorId) {
        AdoptionRequestRow row = requireRow(requestNo);
        if (RequestStatus.valueOf(row.getStatus()) != RequestStatus.APPROVED) {
            throw new BusinessException(ErrorCode.STATE_TRANSITION_INVALID, Map.of("requestNo", requestNo));
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (requests.markAdopted(requestNo, now) == 0) {
            throw new BusinessException(ErrorCode.AUDIT_CONFLICT, Map.of("requestNo", requestNo));
        }
        animals.markAdopted(row.getAnimalId());
        return detail(requestNo, operatorId, true);
    }

    @Transactional
    public RequestView addRevisit(String requestNo, LocalDateTime visitedAt, String note, long reporterId) {
        AdoptionRequestRow row = requireRow(requestNo);
        if (RequestStatus.valueOf(row.getStatus()) != RequestStatus.ADOPTED) {
            throw new BusinessException(ErrorCode.STATE_TRANSITION_INVALID, Map.of("requestNo", requestNo));
        }
        if (visitedAt == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "回访时间必填");
        }
        String safeNote = trim(note);
        if (safeNote == null || safeNote.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "回访记录必填");
        }
        if (safeNote.length() > MAX_HOUSING_NOTE) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "回访记录不能超过 " + MAX_HOUSING_NOTE + " 字");
        }
        List<RevisitView> existing = revisits(row.getId());
        if (existing.size() >= MAX_REVISIT_ROUND) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "已完成三次回访");
        }
        int nextRound = existing.size() + 1;
        requests.insertRevisit(row.getId(), nextRound, visitedAt, safeNote, reporterId, LocalDateTime.now(clock));
        return detail(requestNo, reporterId, true);
    }

    public PageResult<RequestView> mine(long userId, String status, PageQuery query) {
        return page(userId, status, query);
    }

    public PageResult<RequestView> list(String status, PageQuery query) {
        return page(null, status, query);
    }

    public RequestView detail(String requestNo, long viewerId, boolean admin) {
        AdoptionRequestRow row = requireRow(requestNo);
        if (!admin && row.getApplicantId() != viewerId) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, Map.of("requestNo", requestNo));
        }
        return toView(row, revisits(row.getId()));
    }

    private PageResult<RequestView> page(Long userId, String status, PageQuery query) {
        PageQuery safe = query.normalized();
        String normalizedStatus = normalizeStatus(status);
        long total = requests.count(userId, normalizedStatus);
        if (total == 0) {
            return PageResult.of(List.of(), safe.getPage(), safe.getSize(), 0);
        }
        List<RequestView> list = requests.findPage(userId, normalizedStatus, safe.offset(), safe.getSize())
                .stream().map(row -> toView(row, List.of())).toList();
        return PageResult.of(list, safe.getPage(), safe.getSize(), total);
    }

    private AdoptionRequestRow requireRow(String requestNo) {
        return requests.findByNo(requestNo)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RECORD_NOT_FOUND, Map.of("requestNo", requestNo)));
    }

    private void validateMaterial(AdoptionRequestCommand command) {
        if (command == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, Map.of("field", "body"));
        }
        if (!command.guardianConsent()) {
            throw new BusinessException(ErrorCode.ADOPTION_MATERIAL_MISSING, Map.of("field", "guardianConsent"));
        }
        if (command.housingNote() == null || command.housingNote().isBlank()) {
            throw new BusinessException(ErrorCode.ADOPTION_MATERIAL_MISSING, Map.of("field", "housingNote"));
        }
        if (command.contact() == null || command.contact().isBlank()) {
            throw new BusinessException(ErrorCode.ADOPTION_MATERIAL_MISSING, Map.of("field", "contact"));
        }
        if (command.housingNote().trim().length() > MAX_HOUSING_NOTE) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "居住说明不能超过 " + MAX_HOUSING_NOTE + " 字");
        }
    }

    private List<RevisitView> revisits(long requestId) {
        return requests.findRevisits(requestId).stream().map(this::toRevisit).toList();
    }

    private RevisitView toRevisit(AdoptionRevisitRow row) {
        return new RevisitView(
                row.getId(), row.getRequestId(), row.getRound(), row.getVisitedAt(),
                row.getResultNote(), row.getReporterId(), row.getReporterName(), row.getCreatedAt());
    }

    private RequestView toView(AdoptionRequestRow row, List<RevisitView> revisits) {
        RequestStatus status = RequestStatus.valueOf(row.getStatus());
        return new RequestView(
                row.getId(),
                row.getRequestNo(),
                row.getAnimalCode(),
                row.getAnimalName(),
                row.getApplicantId(),
                row.getApplicantName(),
                row.getGuardianConsent() != null && row.getGuardianConsent() != 0,
                row.getHousingNote(),
                row.getContact(),
                status.name(),
                status.label(),
                row.getAuditReason(),
                row.getDecidedAt(),
                row.getAdoptedAt(),
                row.getCreatedAt(),
                revisits);
    }

    private String nextNo(LocalDate today) {
        int sequence = sequences.next("ADOPTION_REQ", Year.now(clock).getValue());
        return "AR" + today.format(NO_DATE) + String.format("%03d", sequence);
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return RequestStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.ENUM_INVALID, Map.of("field", "status"));
        }
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
