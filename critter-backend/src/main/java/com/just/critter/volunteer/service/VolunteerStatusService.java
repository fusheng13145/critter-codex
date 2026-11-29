package com.just.critter.volunteer.service;

import com.just.critter.domain.model.SignupDetailRow;
import com.just.critter.domain.model.SuspendedVolunteerRow;
import com.just.critter.mapper.ScheduleMapper;
import com.just.critter.message.repository.MessageRepository;
import com.just.critter.message.service.MessageType;
import com.just.critter.message.service.MessageWrite;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.volunteer.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 志愿者考勤与排班应用服务。连续三次缺勤置为 SUSPENDED 暂停接单；
 * 被暂停志愿者可申诉，管理员审核后恢复 ACTIVE。
 */
@Service
public class VolunteerStatusService {

    private static final int SUSPEND_THRESHOLD = 3;
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_SUSPENDED = "SUSPENDED";
    private static final String BIZ_TYPE = "VOLUNTEER";

    private final TaskRepository repository;
    private final ScheduleMapper schedules;
    private final MessageRepository messages;
    private final Clock clock;

    public VolunteerStatusService(TaskRepository repository, ScheduleMapper schedules,
                                  MessageRepository messages, Clock clock) {
        this.repository = repository;
        this.schedules = schedules;
        this.messages = messages;
        this.clock = clock;
    }

    @Transactional
    public void markAbsent(long taskId, long userId, long operatorId) {
        TaskSignupRecord signup = repository.findSignup(taskId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RECORD_NOT_FOUND));
        if (signup.checkinAt() != null) {
            throw new BusinessException(ErrorCode.ACTIVE_RELATION_EXISTS, "已签到不可标记缺勤");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (repository.markAbsent(taskId, userId, now) == 0) {
            throw new BusinessException(ErrorCode.ACTIVE_RELATION_EXISTS);
        }
        if (consecutiveAbsent(userId) >= SUSPEND_THRESHOLD) {
            repository.updateVolunteerStatus(userId, STATUS_SUSPENDED, now);
        }
    }

    @Transactional
    public void appeal(long userId) {
        VolunteerRecord volunteer = repository.findVolunteer(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_MISMATCH));
        if (!STATUS_SUSPENDED.equals(volunteer.status())) {
            throw new BusinessException(ErrorCode.STATE_TRANSITION_INVALID, "仅被暂停接单的志愿者可申诉");
        }
        messages.insert(new MessageWrite(userId, MessageType.APPROVAL_RESULT.name(),
                "你的暂停接单申诉已提交，等待动物管理员审核", BIZ_TYPE, String.valueOf(userId),
                null, LocalDateTime.now(clock)));
    }

    @Transactional
    public void restore(long targetUserId, long adminId) {
        VolunteerRecord volunteer = repository.findVolunteer(targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RECORD_NOT_FOUND));
        if (!STATUS_SUSPENDED.equals(volunteer.status())) {
            throw new BusinessException(ErrorCode.STATE_TRANSITION_INVALID, "仅暂停状态可恢复接单");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        repository.updateVolunteerStatus(targetUserId, STATUS_ACTIVE, now);
        messages.insert(new MessageWrite(targetUserId, MessageType.APPROVAL_RESULT.name(),
                "管理员已恢复你的接单资格，可继续报名志愿任务", BIZ_TYPE, String.valueOf(targetUserId),
                adminId, now));
    }

    public List<SuspendedVolunteerView> listSuspended() {
        return repository.findSuspendedVolunteers().stream()
                .map(this::toSuspendedView)
                .toList();
    }

    public List<SignupDetailView> listSignups(long taskId) {
        return repository.findSignupsByTask(taskId).stream()
                .map(this::toSignupView)
                .toList();
    }

    public List<ScheduleView> listSchedule(long userId, LocalDate weekStart) {
        return schedules.findByUserWeek(userId, weekStart).stream()
                .map(row -> new ScheduleView(row.getWeekStart(), row.getSlot(), row.getNote()))
                .toList();
    }

    @Transactional
    public void saveSchedule(long userId, LocalDate weekStart, List<String> slots, String note) {
        if (weekStart == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "周起始日期必填");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        schedules.deleteByUserWeek(userId, weekStart);
        if (slots == null) {
            return;
        }
        for (String slot : slots) {
            String trimmed = slot == null ? null : slot.trim();
            if (trimmed == null || trimmed.isEmpty()) {
                continue;
            }
            schedules.upsert(userId, weekStart, trimmed, note, now);
        }
    }

    private long consecutiveAbsent(long userId) {
        long count = 0;
        for (Boolean flag : repository.recentAbsentFlags(userId)) {
            if (!Boolean.TRUE.equals(flag)) {
                break;
            }
            count++;
        }
        return count;
    }

    private SignupDetailView toSignupView(SignupDetailRow row) {
        boolean checkedIn = row.getCheckinAt() != null;
        return new SignupDetailView(
                row.getId(),
                row.getUserId(),
                row.getUserNo(),
                row.getNickname(),
                row.getSignedAt(),
                row.getCheckinAt(),
                row.getHours() == null ? BigDecimal.ZERO : row.getHours(),
                Boolean.TRUE.equals(row.getAbsent()),
                checkedIn);
    }

    private SuspendedVolunteerView toSuspendedView(SuspendedVolunteerRow row) {        return new SuspendedVolunteerView(
                row.getUserId() == null ? 0L : row.getUserId(),
                row.getUserNo(),
                row.getNickname(),
                row.getTotalHours() == null ? 0 : row.getTotalHours(),
                row.getUpdatedAt());
    }
}
