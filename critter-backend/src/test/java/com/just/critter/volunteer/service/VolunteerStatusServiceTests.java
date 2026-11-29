package com.just.critter.volunteer.service;

import com.just.critter.domain.model.SignupDetailRow;
import com.just.critter.mapper.ScheduleMapper;
import com.just.critter.message.repository.MessageRepository;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.volunteer.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VolunteerStatusServiceTests {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-21T06:00:00Z"), ZoneId.of("Asia/Shanghai"));
    private static final long USER_ID = 1001L;
    private static final long ADMIN_ID = 2001L;

    private TaskRepository repository;
    private ScheduleMapper schedules;
    private MessageRepository messages;
    private VolunteerStatusService service;

    @BeforeEach
    void setUp() {
        repository = mock(TaskRepository.class);
        schedules = mock(ScheduleMapper.class);
        messages = mock(MessageRepository.class);
        service = new VolunteerStatusService(repository, schedules, messages, CLOCK);
    }

    @Test
    @DisplayName("缺勤：连续三次缺勤后将志愿者置为 SUSPENDED")
    void suspendsAfterThreeAbsences() {
        when(repository.findSignup(4L, USER_ID)).thenReturn(Optional.of(
                new com.just.critter.volunteer.service.TaskSignupRecord(
                        21L, 4L, USER_ID, LocalDateTime.now(CLOCK), null, null,
                        BigDecimal.ZERO, false)));
        when(repository.markAbsent(eq(4L), eq(USER_ID), any())).thenReturn(1);
        when(repository.recentAbsentFlags(USER_ID)).thenReturn(List.of(true, true, true));

        service.markAbsent(4L, USER_ID, ADMIN_ID);

        verify(repository).updateVolunteerStatus(eq(USER_ID), eq("SUSPENDED"), any());
    }

    @Test
    @DisplayName("报名人明细：返回报名人考勤状态视图")
    void listSignupsMapsRows() {
        SignupDetailRow row = new SignupDetailRow();
        row.setId(21L);
        row.setUserId(USER_ID);
        row.setUserNo("2023010173");
        row.setNickname("小青");
        row.setSignedAt(LocalDateTime.now(CLOCK));
        row.setHours(BigDecimal.ZERO);
        row.setAbsent(false);
        when(repository.findSignupsByTask(4L)).thenReturn(List.of(row));

        List<SignupDetailView> views = service.listSignups(4L);

        assertThat(views).singleElement().satisfies(view -> {
            assertThat(view.userId()).isEqualTo(USER_ID);
            assertThat(view.userNo()).isEqualTo("2023010173");
            assertThat(view.checkedIn()).isFalse();
            assertThat(view.absent()).isFalse();
        });
    }

    @Test
    @DisplayName("申诉：仅被暂停接单的志愿者可申诉，否则返回 30402")
    void appealOnlySuspended() {
        when(repository.findVolunteer(USER_ID)).thenReturn(Optional.of(
                new VolunteerRecord("ACTIVE", BigDecimal.ZERO)));

        assertThatThrownBy(() -> service.appeal(USER_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30402));
    }

    @Test
    @DisplayName("申诉：暂停状态提交后写受理通知")
    void appealNotifies() {
        when(repository.findVolunteer(USER_ID)).thenReturn(Optional.of(
                new VolunteerRecord("SUSPENDED", BigDecimal.ZERO)));

        service.appeal(USER_ID);

        verify(messages).insert(any());
    }

    @Test
    @DisplayName("恢复：仅暂停状态可恢复，普通志愿者返回 30402")
    void restoreOnlySuspended() {
        when(repository.findVolunteer(USER_ID)).thenReturn(Optional.of(
                new VolunteerRecord("ACTIVE", BigDecimal.ZERO)));

        assertThatThrownBy(() -> service.restore(USER_ID, ADMIN_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30402));
    }

    @Test
    @DisplayName("恢复：暂停志愿者恢复为 ACTIVE 并通知本人")
    void restoreActivates() {
        when(repository.findVolunteer(USER_ID)).thenReturn(Optional.of(
                new VolunteerRecord("SUSPENDED", BigDecimal.ZERO)));

        service.restore(USER_ID, ADMIN_ID);

        verify(repository).updateVolunteerStatus(eq(USER_ID), eq("ACTIVE"), any());
        verify(messages).insert(any());
    }
}
