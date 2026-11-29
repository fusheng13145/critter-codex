package com.just.critter.adopt.service;

import com.just.critter.adopt.domain.AdoptionStatus;
import com.just.critter.adopt.domain.VisitStatus;
import com.just.critter.adopt.repository.AdoptionRepository;
import com.just.critter.adopt.repository.AdoptionVisitRepository;
import com.just.critter.support.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdoptionVisitServiceTests {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-21T06:00:00Z"), ZoneId.of("Asia/Shanghai"));
    private static final long OWNER_ID = 1001L;
    private static final long OTHER_ID = 2002L;

    private AdoptionRepository adoptions;
    private AdoptionVisitRepository visits;
    private AdoptionVisitService service;

    @BeforeEach
    void setUp() {
        adoptions = mock(AdoptionRepository.class);
        visits = mock(AdoptionVisitRepository.class);
        service = new AdoptionVisitService(adoptions, visits, CLOCK);
    }

    @Test
    @DisplayName("预约：非本人提交返回 20002")
    void rejectOutsiderCreate() {
        when(adoptions.findDetail("AD-20261121001")).thenReturn(Optional.of(
                detail(1L, OTHER_ID, AdoptionStatus.ACTIVE)));

        assertThatThrownBy(() -> service.create("AD-20261121001", OWNER_ID, future(), "来看猫"))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(20002));
    }

    @Test
    @DisplayName("预约：关系已终止后新预约返回 20002")
    void rejectTerminatedRelation() {
        when(adoptions.findDetail("AD-20261121001")).thenReturn(Optional.of(
                detail(1L, OWNER_ID, AdoptionStatus.TERMINATED)));

        assertThatThrownBy(() -> service.create("AD-20261121001", OWNER_ID, future(), "来看猫"))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(20002));
    }

    @Test
    @DisplayName("查看：非本人且非管理员返回 20002")
    void rejectOutsiderViewer() {
        when(adoptions.findDetail("AD-20261121001")).thenReturn(Optional.of(
                detail(1L, OTHER_ID, AdoptionStatus.ACTIVE)));

        assertThatThrownBy(() -> service.list("AD-20261121001", OWNER_ID, false))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(20002));
    }

    @Test
    @DisplayName("预约：生效认养人提交成功并落库")
    void ownerActiveCreatesVisit() {
        when(adoptions.findDetail("AD-20261121001")).thenReturn(Optional.of(
                detail(1L, OWNER_ID, AdoptionStatus.ACTIVE)));
        when(visits.save(any())).thenReturn(new AdoptionVisitRecord(
                9L, 1L, OWNER_ID, "CAT-1", future(), "来看猫",
                VisitStatus.PENDING, null, null, LocalDateTime.now(CLOCK)));

        AdoptionVisitView view = service.create("AD-20261121001", OWNER_ID, future(), "来看猫");

        assertThat(view.status()).isEqualTo("PENDING");
        verify(visits).save(any());
    }

    private AdoptionDetailRecord detail(long id, long userId, AdoptionStatus status) {
        return new AdoptionDetailRecord(id, "AD-20261121001", userId, "昵称", "CAT-1", "猫",
                0L, "方案", 100, null, status, "138", null, null, null, null, null,
                LocalDateTime.now(CLOCK));
    }

    private LocalDateTime future() {
        return LocalDateTime.now(CLOCK).plusDays(3);
    }
}
