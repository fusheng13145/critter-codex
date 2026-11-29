package com.just.critter.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.just.critter.domain.model.AdoptionVisitEntity;
import com.just.critter.domain.model.AdoptionVisitRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AdoptionVisitMapper extends BaseMapper<AdoptionVisitEntity> {

    @Select("""
            SELECT v.id, v.adoption_id AS adoptionId, v.user_id AS userId, v.animal_code AS animalCode,
                   v.planned_at AS plannedAt, v.note, v.status, v.reviewer_id AS reviewerId,
                   u.nickname AS reviewerName, v.review_note AS reviewNote, v.created_at AS createdAt
            FROM adoption_visit v
            LEFT JOIN sys_user u ON u.id = v.reviewer_id
            WHERE v.adoption_id = #{adoptionId}
            ORDER BY v.planned_at DESC, v.id DESC
            """)
    List<AdoptionVisitRow> findByAdoption(@Param("adoptionId") long adoptionId);

    @Select("""
            SELECT v.id, v.adoption_id AS adoptionId, v.user_id AS userId, v.animal_code AS animalCode,
                   v.planned_at AS plannedAt, v.note, v.status, v.reviewer_id AS reviewerId,
                   u.nickname AS reviewerName, v.review_note AS reviewNote, v.created_at AS createdAt
            FROM adoption_visit v
            LEFT JOIN sys_user u ON u.id = v.reviewer_id
            WHERE v.id = #{id}
            """)
    AdoptionVisitRow findById(@Param("id") long id);

    @Update("""
            UPDATE adoption_visit
            SET status = #{status},
                reviewer_id = #{reviewerId},
                reviewed_at = #{reviewedAt},
                review_note = #{reviewNote},
                updated_at = #{reviewedAt}
            WHERE id = #{id} AND status = 'PENDING'
            """)
    int decide(@Param("id") long id,
               @Param("status") String status,
               @Param("reviewerId") long reviewerId,
               @Param("reviewNote") String reviewNote,
               @Param("reviewedAt") LocalDateTime reviewedAt);
}
