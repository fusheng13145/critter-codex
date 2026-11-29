package com.just.critter.adopt.repository;

import com.just.critter.domain.model.AdoptionRequestEntity;
import com.just.critter.domain.model.AdoptionRequestRow;
import com.just.critter.domain.model.AdoptionRevisitRow;
import com.just.critter.mapper.AdoptionRequestMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MyBatisAdoptionRequestRepository implements AdoptionRequestRepository {

    private final AdoptionRequestMapper mapper;

    public MyBatisAdoptionRequestRepository(AdoptionRequestMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public long count(Long userId, String status) {
        return mapper.count(userId, status);
    }

    @Override
    public List<AdoptionRequestRow> findPage(Long userId, String status, long offset, int size) {
        return mapper.findPage(userId, status, offset, size);
    }

    @Override
    public Optional<AdoptionRequestRow> findByNo(String requestNo) {
        return Optional.ofNullable(mapper.findByNo(requestNo));
    }

    @Override
    public long countOpenByAnimal(long animalId) {
        return mapper.countOpenByAnimal(animalId);
    }

    @Override
    public String save(AdoptionRequestWrite write) {
        AdoptionRequestEntity entity = new AdoptionRequestEntity();
        entity.setRequestNo(write.requestNo());
        entity.setAnimalId(write.animalId());
        entity.setAnimalCode(write.animalCode());
        entity.setApplicantId(write.applicantId());
        entity.setGuardianConsent(write.guardianConsent() ? 1 : 0);
        entity.setHousingNote(write.housingNote());
        entity.setContact(write.contact());
        entity.setStatus(com.just.critter.adopt.domain.RequestStatus.PENDING_AUDIT.name());
        entity.setCreatedAt(write.createdAt());
        entity.setUpdatedAt(write.createdAt());
        entity.setCreatedBy(write.applicantId());
        mapper.insert(entity);
        return entity.getRequestNo();
    }

    @Override
    public int audit(String requestNo, String status, long auditorId, String reason, LocalDateTime decidedAt) {
        return mapper.audit(requestNo, status, auditorId, reason, decidedAt);
    }

    @Override
    public int markAdopted(String requestNo, LocalDateTime adoptedAt) {
        return mapper.markAdopted(requestNo, adoptedAt);
    }

    @Override
    public int insertRevisit(long requestId, int round, LocalDateTime visitedAt, String resultNote,
                             long reporterId, LocalDateTime createdAt) {
        return mapper.insertRevisit(requestId, round, visitedAt, resultNote, reporterId, createdAt);
    }

    @Override
    public List<AdoptionRevisitRow> findRevisits(long requestId) {
        return mapper.findRevisits(requestId);
    }
}
