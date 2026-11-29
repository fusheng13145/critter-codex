package com.just.critter.mapper;

import com.just.critter.domain.model.VolunteerScheduleRow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ScheduleMapper {

    @Select("""
            <script>
            SELECT id, user_id AS userId, week_start AS weekStart, slot, note, created_at AS createdAt
            FROM volunteer_schedule
            WHERE user_id = #{userId}
            <if test="weekStart != null">AND week_start = #{weekStart}</if>
            ORDER BY slot ASC, id ASC
            </script>
            """)
    List<VolunteerScheduleRow> findByUserWeek(@Param("userId") long userId,
                                              @Param("weekStart") LocalDate weekStart);

    @Delete("""
            DELETE FROM volunteer_schedule
            WHERE user_id = #{userId} AND week_start = #{weekStart}
            """)
    int deleteByUserWeek(@Param("userId") long userId, @Param("weekStart") LocalDate weekStart);

    @Insert("""
            INSERT INTO volunteer_schedule
                (user_id, week_start, slot, note, created_at, updated_at, created_by)
            VALUES
                (#{userId}, #{weekStart}, #{slot}, #{note}, #{now}, #{now}, #{userId})
            ON DUPLICATE KEY UPDATE note = VALUES(note), updated_at = VALUES(updated_at)
            """)
    int upsert(@Param("userId") long userId,
               @Param("weekStart") LocalDate weekStart,
               @Param("slot") String slot,
               @Param("note") String note,
               @Param("now") LocalDateTime now);
}
