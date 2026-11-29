package com.just.critter.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.just.critter.domain.model.AdoptionRequestEntity;
import com.just.critter.domain.model.AdoptionRequestRow;
import com.just.critter.domain.model.AdoptionRevisitRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AdoptionRequestMapper extends BaseMapper<AdoptionRequestEntity> {

    @Select("""
            SELECT COUNT(*)
            FROM adoption_request
            WHERE (#{userId} IS NULL OR applicant_id = #{userId})
              AND (#{status} IS NULL OR status = #{status})
            """)
    long count(@Param("userId") Long userId, @Param("status") String status);

    @Select("""
            <script>
            SELECT r.id, r.request_no AS requestNo, r.animal_id AS animalId, r.animal_code AS animalCode,
                   an.name AS animalName, r.applicant_id AS applicantId, u.nickname AS applicantName,
                   r.guardian_consent AS guardianConsent, r.housing_note AS housingNote, r.contact,
                   r.status, r.audit_reason AS auditReason, r.decided_at AS decidedAt,
                   r.adopted_at AS adoptedAt, r.created_at AS createdAt
            FROM adoption_request r
            LEFT JOIN animal an ON an.id = r.animal_id
            LEFT JOIN sys_user u ON u.id = r.applicant_id
            <where>
              <if test="userId != null">AND r.applicant_id = #{userId}</if>
              <if test="status != null and status != ''">AND r.status = #{status}</if>
            </where>
            ORDER BY r.created_at DESC, r.id DESC
            LIMIT #{size} OFFSET #{offset}
            </script>
            """)
    List<AdoptionRequestRow> findPage(@Param("userId") Long userId,
                                      @Param("status") String status,
                                      @Param("offset") long offset,
                                      @Param("size") int size);

    @Select("""
            SELECT r.id, r.request_no AS requestNo, r.animal_id AS animalId, r.animal_code AS animalCode,
                   an.name AS animalName, r.applicant_id AS applicantId, u.nickname AS applicantName,
                   r.guardian_consent AS guardianConsent, r.housing_note AS housingNote, r.contact,
                   r.status, r.audit_reason AS auditReason, r.decided_at AS decidedAt,
                   r.adopted_at AS adoptedAt, r.created_at AS createdAt
            FROM adoption_request r
            LEFT JOIN animal an ON an.id = r.animal_id
            LEFT JOIN sys_user u ON u.id = r.applicant_id
            WHERE r.request_no = #{requestNo}
            """)
    AdoptionRequestRow findByNo(@Param("requestNo") String requestNo);

    @Select("""
            SELECT COUNT(*)
            FROM adoption_request
            WHERE animal_id = #{animalId}
              AND status IN ('PENDING_AUDIT', 'APPROVED')
            """)
    long countOpenByAnimal(@Param("animalId") long animalId);

    @Select("""
            SELECT rv.id, rv.request_id AS requestId, rv.round, rv.visited_at AS visitedAt,
                   rv.result_note AS resultNote, rv.reporter_id AS reporterId,
                   u.nickname AS reporterName, rv.created_at AS createdAt
            FROM adoption_revisit rv
            LEFT JOIN sys_user u ON u.id = rv.reporter_id
            WHERE rv.request_id = #{requestId}
            ORDER BY rv.round ASC, rv.id ASC
            """)
    List<AdoptionRevisitRow> findRevisits(@Param("requestId") long requestId);

    @Insert("""
            INSERT INTO adoption_revisit
                (request_id, round, visited_at, result_note, reporter_id, created_by, created_at, updated_at)
            VALUES
                (#{requestId}, #{round}, #{visitedAt}, #{resultNote}, #{reporterId}, #{reporterId}, #{createdAt}, #{createdAt})
            """)
    int insertRevisit(@Param("requestId") long requestId,
                      @Param("round") int round,
                      @Param("visitedAt") LocalDateTime visitedAt,
                      @Param("resultNote") String resultNote,
                      @Param("reporterId") long reporterId,
                      @Param("createdAt") LocalDateTime createdAt);

    @Update("""
            UPDATE adoption_request
            SET status = #{status}, auditor_id = #{auditorId}, audit_reason = #{reason},
                decided_at = #{decidedAt}, updated_at = #{decidedAt}
            WHERE request_no = #{requestNo} AND status = 'PENDING_AUDIT'
            """)
    int audit(@Param("requestNo") String requestNo,
              @Param("status") String status,
              @Param("auditorId") long auditorId,
              @Param("reason") String reason,
              @Param("decidedAt") LocalDateTime decidedAt);

    @Update("""
            UPDATE adoption_request
            SET status = 'ADOPTED', adopted_at = #{adoptedAt}, updated_at = #{adoptedAt}
            WHERE request_no = #{requestNo} AND status = 'APPROVED'
            """)
    int markAdopted(@Param("requestNo") String requestNo, @Param("adoptedAt") LocalDateTime adoptedAt);
}
