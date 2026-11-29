package com.just.critter.mapper;

import com.just.critter.domain.model.TaskEntity;
import com.just.critter.domain.model.TaskRow;
import com.just.critter.domain.model.TaskSignupEntity;
import com.just.critter.domain.model.TaskSignupRow;
import com.just.critter.domain.model.HoursDetailRow;
import com.just.critter.domain.model.SignupDetailRow;
import com.just.critter.domain.model.SuspendedVolunteerRow;
import com.just.critter.domain.model.VolunteerRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TaskMapper {

    @Select("""
            SELECT status, total_hours AS totalHours
            FROM volunteer
            WHERE user_id = #{userId}
            """)
    VolunteerRow findVolunteer(@Param("userId") long userId);

    /**
     * 身份审批通过后补建志愿者档案：同一事务里角色已 GRANTED，但业务侧 volunteer 行可能缺失，
     * 首次接单时按 ACTIVE 建档；已有记录保持原状态，仅把遗留的 PENDING 激活。
     */
    @Insert("""
            INSERT INTO volunteer (user_id, status, total_hours, created_by)
            VALUES (#{userId}, 'ACTIVE', 0.0, #{userId})
            ON DUPLICATE KEY UPDATE
              status = CASE WHEN status = 'PENDING' THEN 'ACTIVE' ELSE status END
            """)
    int ensureVolunteer(@Param("userId") long userId);

    @Select("""
            SELECT COUNT(*) FROM base_point WHERE id = #{pointId}
            """)
    long countPoint(@Param("pointId") long pointId);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM task t
            WHERE 1 = 1
            <if test="status != null">AND t.status = #{status}</if>
            <if test="type != null">AND t.type = #{type}</if>
            </script>
            """)
    long countTasks(@Param("status") String status, @Param("type") String type);

    @Select("""
            <script>
            SELECT t.id,
                   t.task_no AS taskNo,
                   t.title,
                   t.type,
                   t.description,
                   t.point_id AS pointId,
                   p.point_name AS pointName,
                   t.start_at AS startAt,
                   t.quota,
                   t.joined,
                   t.duration_hours AS durationHours,
                   t.status,
                   s.signed_at AS signedAt,
                   s.checkin_at AS checkinAt,
                   s.absent
            FROM task t
            LEFT JOIN base_point p ON p.id = t.point_id
            LEFT JOIN task_signup s ON s.task_id = t.id AND s.user_id = #{viewerId}
            WHERE 1 = 1
            <if test="status != null">AND t.status = #{status}</if>
            <if test="type != null">AND t.type = #{type}</if>
            ORDER BY t.start_at ASC, t.id ASC
            LIMIT #{size} OFFSET #{offset}
            </script>
            """)
    List<TaskRow> findTasks(@Param("status") String status, @Param("type") String type,
                            @Param("viewerId") long viewerId, @Param("offset") long offset,
                            @Param("size") int size);

    @Insert("""
            INSERT INTO task
                (task_no, title, type, description, point_id, start_at, quota,
                 duration_hours, joined, status, created_at, updated_at, created_by)
            VALUES
                (#{taskNo}, #{title}, #{type}, #{description}, #{pointId}, #{startAt}, #{quota},
                 #{durationHours}, #{joined}, #{status}, #{createdAt}, #{updatedAt}, #{createdBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertTask(TaskEntity entity);

    @Select("""
            SELECT t.id,
                   t.task_no AS taskNo,
                   t.title,
                   t.type,
                   t.description,
                   t.point_id AS pointId,
                   p.point_name AS pointName,
                   t.start_at AS startAt,
                   t.quota,
                   t.joined,
                   t.duration_hours AS durationHours,
                   t.status
            FROM task t
            LEFT JOIN base_point p ON p.id = t.point_id
            WHERE t.id = #{taskId}
            """)
    TaskRow findTask(@Param("taskId") long taskId);

    @Select("""
            SELECT t.id,
                   t.task_no AS taskNo,
                   t.title,
                   t.type,
                   t.description,
                   t.point_id AS pointId,
                   t.start_at AS startAt,
                   t.quota,
                   t.joined,
                   t.duration_hours AS durationHours,
                   t.status
            FROM task t
            WHERE t.id = #{taskId}
            FOR UPDATE
            """)
    TaskRow findTaskForUpdate(@Param("taskId") long taskId);

    @Select("""
            SELECT s.id,
                   s.task_id AS taskId,
                   s.user_id AS userId,
                   s.signed_at AS signedAt,
                   s.checkin_at AS checkinAt,
                   s.checkin_photo AS checkinPhoto,
                   s.hours,
                   s.absent
            FROM task_signup s
            WHERE s.task_id = #{taskId} AND s.user_id = #{userId}
            """)
    TaskSignupRow findSignup(@Param("taskId") long taskId, @Param("userId") long userId);

    @Insert("""
            INSERT INTO task_signup
                (task_id, user_id, signed_at, absent, created_at, updated_at, created_by)
            VALUES
                (#{taskId}, #{userId}, #{signedAt}, 0, #{signedAt}, #{signedAt}, #{createdBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSignup(TaskSignupEntity entity);

    @Update("""
            UPDATE task
            SET joined = joined + 1, updated_at = #{updatedAt}
            WHERE id = #{taskId}
            """)
    int incrementJoined(@Param("taskId") long taskId, @Param("updatedAt") LocalDateTime updatedAt);

    /** 只允许取消未打卡的报名；已打卡记录保留考勤与时长。 */
    @Delete("""
            DELETE FROM task_signup
            WHERE task_id = #{taskId} AND user_id = #{userId}
              AND checkin_at IS NULL AND absent = 0
            """)
    int deleteSignup(@Param("taskId") long taskId, @Param("userId") long userId);

    /** 取消报名后释放名额；满额任务回到报名中。 */
    @Update("""
            UPDATE task
            SET joined = GREATEST(joined - 1, 0),
                status = CASE WHEN status = 'FULL' THEN 'OPEN' ELSE status END,
                updated_at = #{updatedAt}
            WHERE id = #{taskId}
            """)
    int decrementJoined(@Param("taskId") long taskId, @Param("updatedAt") LocalDateTime updatedAt);

    @Update("""
            UPDATE task
            SET status = 'FULL', updated_at = #{updatedAt}
            WHERE id = #{taskId} AND joined >= quota
            """)
    int markFull(@Param("taskId") long taskId, @Param("updatedAt") LocalDateTime updatedAt);

    @Update("""
            UPDATE task_signup
            SET checkin_at = #{checkinAt},
                checkin_photo = #{photo},
                hours = #{hours},
                updated_at = #{checkinAt}
            WHERE task_id = #{taskId} AND user_id = #{userId} AND checkin_at IS NULL
            """)
    int checkin(@Param("taskId") long taskId, @Param("userId") long userId,
                @Param("checkinAt") LocalDateTime checkinAt, @Param("photo") String photo,
                @Param("hours") BigDecimal hours);

    @Update("""
            UPDATE volunteer
            SET total_hours = total_hours + #{hours}, updated_at = #{updatedAt}
            WHERE user_id = #{userId}
            """)
    int addVolunteerHours(@Param("userId") long userId, @Param("hours") BigDecimal hours,
                          @Param("updatedAt") LocalDateTime updatedAt);

    @Select("""
            SELECT COUNT(*)
            FROM task_signup
            WHERE user_id = #{userId}
            """)
    long countMyTasks(@Param("userId") long userId);

    @Select("""
            SELECT s.id,
                   t.id AS taskId,
                   t.task_no AS taskNo,
                   t.title,
                   t.start_at AS startAt,
                   s.signed_at AS signedAt,
                   s.checkin_at AS checkinAt,
                   s.hours,
                   t.status AS taskStatus,
                   s.absent
            FROM task_signup s
            JOIN task t ON t.id = s.task_id
            WHERE s.user_id = #{userId}
            ORDER BY t.start_at DESC, s.id DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<TaskSignupRow> findMyTasks(@Param("userId") long userId,
                                    @Param("offset") long offset, @Param("size") int size);

    @Select("""
            <script>
            SELECT t.task_no AS taskNo,
                   t.title,
                   t.start_at AS startAt,
                   s.hours
            FROM task_signup s
            JOIN task t ON t.id = s.task_id
            WHERE s.user_id = #{userId}
              AND s.checkin_at IS NOT NULL
              AND s.absent = 0
            <if test="from != null">AND t.start_at &gt;= #{from}</if>
            <if test="toExclusive != null">AND t.start_at &lt; #{toExclusive}</if>
            ORDER BY t.start_at ASC, s.id ASC
            </script>
            """)
    List<HoursDetailRow> findHoursDetail(@Param("userId") long userId,
                                         @Param("from") LocalDateTime from,
                                         @Param("toExclusive") LocalDateTime toExclusive);

    @Select("""
            SELECT s.id,
                   s.user_id AS userId,
                   u.user_no AS userNo,
                   u.nickname,
                   s.signed_at AS signedAt,
                   s.checkin_at AS checkinAt,
                   s.hours,
                   s.absent
            FROM task_signup s
            LEFT JOIN sys_user u ON u.id = s.user_id
            WHERE s.task_id = #{taskId}
            ORDER BY s.signed_at ASC, s.id ASC
            """)
    List<SignupDetailRow> findSignupsByTask(@Param("taskId") long taskId);

    @Update("""
            UPDATE task_signup
            SET absent = 1, updated_at = #{updatedAt}
            WHERE task_id = #{taskId} AND user_id = #{userId} AND checkin_at IS NULL
            """)
    int markAbsent(@Param("taskId") long taskId, @Param("userId") long userId,
                   @Param("updatedAt") LocalDateTime updatedAt);

    @Select("""
            SELECT absent
            FROM task_signup
            WHERE user_id = #{userId}
            ORDER BY signed_at DESC, id DESC
            LIMIT 10
            """)
    List<Boolean> recentAbsentFlags(@Param("userId") long userId);

    @Update("""
            UPDATE volunteer
            SET status = #{status}, updated_at = #{updatedAt}
            WHERE user_id = #{userId}
            """)
    int updateVolunteerStatus(@Param("userId") long userId, @Param("status") String status,
                              @Param("updatedAt") LocalDateTime updatedAt);

    @Select("""
            SELECT v.user_id AS userId,
                   u.user_no AS userNo,
                   u.nickname,
                   v.total_hours AS totalHours,
                   v.updated_at AS updatedAt
            FROM volunteer v
            JOIN sys_user u ON u.id = v.user_id
            WHERE v.status = 'SUSPENDED'
            ORDER BY v.updated_at DESC
            """)
    List<SuspendedVolunteerRow> findSuspendedVolunteers();
}
