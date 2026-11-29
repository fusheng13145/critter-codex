package com.just.critter.adopt.repository;

import com.just.critter.adopt.domain.VisitStatus;
import com.just.critter.adopt.service.AdoptionVisitRecord;
import com.just.critter.adopt.service.AdoptionVisitWrite;
import com.just.critter.domain.model.AdoptionVisitEntity;
import com.just.critter.domain.model.AdoptionVisitRow;
import com.just.critter.mapper.AdoptionVisitMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MyBatisAdoptionVisitRepository implements AdoptionVisitRepository {

    private final AdoptionVisitMapper mapper;

    public MyBatisAdoptionVisitRepository(AdoptionVisitMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AdoptionVisitRecord save(AdoptionVisitWrite write) {
        AdoptionVisitEntity entity = new AdoptionVisitEntity();
        entity.setAdoptionId(write.adoptionId());
        entity.setUserId(write.userId());
        entity.setAnimalCode(write.animalCode());
        entity.setPlannedAt(write.plannedAt());
        entity.setNote(write.note());
        entity.setStatus(VisitStatus.PENDING.name());
        entity.setCreatedAt(write.createdAt());
        entity.setUpdatedAt(write.createdAt());
        entity.setCreatedBy(write.userId());
        mapper.insert(entity);
        return toRecord(mapper.findById(entity.getId()));
    }

    @Override
    public List<AdoptionVisitRecord> findByAdoption(long adoptionId) {
        return mapper.findByAdoption(adoptionId).stream().map(this::toRecord).toList();
    }

    @Override
    public Optional<AdoptionVisitRecord> findById(long visitId) {
        return Optional.ofNullable(mapper.findById(visitId)).map(this::toRecord);
    }

    @Override
    public int decide(long visitId, VisitStatus status, long reviewerId, String reviewNote, LocalDateTime reviewedAt) {
        return mapper.decide(visitId, status.name(), reviewerId, reviewNote, reviewedAt);
    }

    private AdoptionVisitRecord toRecord(AdoptionVisitRow row) {
        return new AdoptionVisitRecord(
                row.getId(),
                row.getAdoptionId(),
                row.getUserId(),
                row.getAnimalCode(),
                row.getPlannedAt(),
                row.getNote(),
                VisitStatus.valueOf(row.getStatus()),
                row.getReviewerName(),
                row.getReviewNote(),
                row.getCreatedAt());
    }
}
