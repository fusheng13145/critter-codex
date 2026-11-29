package com.just.critter.adopt.service;

import com.just.critter.adopt.domain.AdoptableAnimal;
import com.just.critter.adopt.domain.AdoptionRequestCommand;
import com.just.critter.adopt.repository.AdoptableAnimalRepository;
import com.just.critter.adopt.repository.AdoptionRequestRepository;
import com.just.critter.domain.archive.SequencePort;
import com.just.critter.domain.enums.AnimalStatus;
import com.just.critter.domain.model.AdoptionRequestRow;
import com.just.critter.domain.model.AdoptionRevisitRow;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdoptionRequestServiceTests {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-21T06:00:00Z"), ZoneId.of("Asia/Shanghai"));
    private static final long USER_ID = 1001L;
    private static final long ADMIN_ID = 2001L;

    private AdoptableAnimalRepository animals;
    private AdoptionRequestRepository requests;
    private SequencePort sequences;
    private AdoptionRequestService service;

    @BeforeEach
    void setUp() {
        animals = mock(AdoptableAnimalRepository.class);
        requests = mock(AdoptionRequestRepository.class);
        sequences = mock(SequencePort.class);
        service = new AdoptionRequestService(animals, requests, sequences, CLOCK);
    }

    @Test
    @DisplayName("提交：缺少监护人同意 / 居住说明 / 联系方式返回 30409")
    void rejectsMissingMaterial() {
        assertThatThrownBy(() -> service.submit(
                new AdoptionRequestCommand("CAT-1", false, "有独立阳台", "13800000000"), USER_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30409));

        assertThatThrownBy(() -> service.submit(
                new AdoptionRequestCommand("CAT-1", true, "  ", "13800000000"), USER_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30409));

        assertThatThrownBy(() -> service.submit(
                new AdoptionRequestCommand("CAT-1", true, "有独立阳台", "  "), USER_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30409));
    }

    @Test
    @DisplayName("提交：动物处于不可领养状态返回 30406")
    void rejectsNotAdoptableAnimal() {
        when(animals.lockByCode("CAT-1")).thenReturn(Optional.of(
                new AdoptableAnimal(1L, "CAT-1", AnimalStatus.ADOPTED)));

        assertThatThrownBy(() -> service.submit(
                new AdoptionRequestCommand("CAT-1", true, "有独立阳台", "13800000000"), USER_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30406));
    }

    @Test
    @DisplayName("提交：动物已有在途申请返回 30404")
    void rejectsOpenRequestExists() {
        when(animals.lockByCode("CAT-1")).thenReturn(Optional.of(
                new AdoptableAnimal(1L, "CAT-1", AnimalStatus.ON_CAMPUS)));
        when(requests.countOpenByAnimal(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.submit(
                new AdoptionRequestCommand("CAT-1", true, "有独立阳台", "13800000000"), USER_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30404));
    }

    @Test
    @DisplayName("审核：驳回必须填写理由，否则返回 30401")
    void rejectRequiresReason() {
        when(requests.findByNo("AR20261121001")).thenReturn(Optional.of(row("PENDING_AUDIT", USER_ID)));

        assertThatThrownBy(() -> service.audit("AR20261121001", false, "  ", ADMIN_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30401));
    }

    @Test
    @DisplayName("回访：已完成三次回访后拒绝继续登记，返回 30301")
    void rejectsRevisitAfterThreeRounds() {
        when(requests.findByNo("AR20261121001")).thenReturn(Optional.of(row("ADOPTED", USER_ID)));
        when(requests.findRevisits(7L)).thenReturn(List.of(revisit(1), revisit(2), revisit(3)));

        assertThatThrownBy(() -> service.addRevisit("AR20261121001",
                LocalDateTime.of(2026, 11, 25, 10, 0), "适应良好", ADMIN_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30301));
    }

    @Test
    @DisplayName("回访：非已离校领养状态不可登记，返回 30402")
    void rejectsRevisitBeforeAdopted() {
        when(requests.findByNo("AR20261121001")).thenReturn(Optional.of(row("APPROVED", USER_ID)));
        when(requests.findRevisits(7L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.addRevisit("AR20261121001",
                LocalDateTime.of(2026, 11, 25, 10, 0), "适应良好", ADMIN_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(30402));
    }

    private AdoptionRequestRow row(String status, long applicantId) {
        AdoptionRequestRow row = new AdoptionRequestRow();
        row.setId(7L);
        row.setRequestNo("AR20261121001");
        row.setAnimalId(1L);
        row.setAnimalCode("CAT-1");
        row.setApplicantId(applicantId);
        row.setStatus(status);
        row.setCreatedAt(LocalDateTime.of(2026, 11, 21, 14, 0));
        return row;
    }

    private AdoptionRevisitRow revisit(int round) {
        AdoptionRevisitRow row = new AdoptionRevisitRow();
        row.setId((long) round);
        row.setRequestId(7L);
        row.setRound(round);
        row.setVisitedAt(LocalDateTime.of(2026, 11, 25 + round, 10, 0));
        row.setResultNote("回访记录");
        row.setReporterId(ADMIN_ID);
        return row;
    }
}
