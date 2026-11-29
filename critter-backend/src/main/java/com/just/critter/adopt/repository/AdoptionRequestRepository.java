package com.just.critter.adopt.repository;

import com.just.critter.domain.model.AdoptionRequestRow;
import com.just.critter.domain.model.AdoptionRevisitRow;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 离校领养申请持久化端口。
 */
public interface AdoptionRequestRepository {

    long count(Long userId, String status);

    List<AdoptionRequestRow> findPage(Long userId, String status, long offset, int size);

    Optional<AdoptionRequestRow> findByNo(String requestNo);

    long countOpenByAnimal(long animalId);

    String save(AdoptionRequestWrite write);

    int audit(String requestNo, String status, long auditorId, String reason, LocalDateTime decidedAt);

    int markAdopted(String requestNo, LocalDateTime adoptedAt);

    int insertRevisit(long requestId, int round, LocalDateTime visitedAt, String resultNote,
                      long reporterId, LocalDateTime createdAt);

    List<AdoptionRevisitRow> findRevisits(long requestId);
}
