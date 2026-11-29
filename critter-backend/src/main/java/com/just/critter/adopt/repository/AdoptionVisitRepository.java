package com.just.critter.adopt.repository;

import com.just.critter.adopt.domain.VisitStatus;
import com.just.critter.adopt.service.AdoptionVisitRecord;
import com.just.critter.adopt.service.AdoptionVisitWrite;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 探视预约持久化端口。
 */
public interface AdoptionVisitRepository {

    AdoptionVisitRecord save(AdoptionVisitWrite write);

    List<AdoptionVisitRecord> findByAdoption(long adoptionId);

    Optional<AdoptionVisitRecord> findById(long visitId);

    int decide(long visitId, VisitStatus status, long reviewerId, String reviewNote, LocalDateTime reviewedAt);
}
