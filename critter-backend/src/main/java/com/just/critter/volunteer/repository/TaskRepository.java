package com.just.critter.volunteer.repository;

import com.just.critter.domain.model.HoursDetailRow;
import com.just.critter.domain.model.SignupDetailRow;
import com.just.critter.domain.model.SuspendedVolunteerRow;
import com.just.critter.volunteer.service.SignupWrite;
import com.just.critter.volunteer.service.TaskRecord;
import com.just.critter.volunteer.service.TaskSignupRecord;
import com.just.critter.volunteer.service.TaskSignupView;
import com.just.critter.volunteer.service.TaskWrite;
import com.just.critter.volunteer.service.VolunteerRecord;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TaskRepository {

    Optional<VolunteerRecord> findVolunteer(long userId);

    /** 志愿身份已授予但业务档案缺失时补建 ACTIVE 档案（幂等）。 */
    void ensureVolunteer(long userId);

    boolean pointExists(long pointId);

    long countTasks(String status, String type, long viewerId);

    List<TaskRecord> findTasks(String status, String type, long viewerId, long offset, int size);

    TaskRecord insert(TaskWrite write);

    Optional<TaskRecord> findTask(long taskId);

    Optional<TaskRecord> findTaskForUpdate(long taskId);

    Optional<TaskSignupRecord> findSignup(long taskId, long userId);

    long insertSignup(SignupWrite write);

    int incrementJoined(long taskId, LocalDateTime updatedAt);

    /** 取消未打卡的报名并释放名额；返回受影响行数。 */
    int deleteSignup(long taskId, long userId);

    int decrementJoined(long taskId, LocalDateTime updatedAt);

    int markFull(long taskId, LocalDateTime updatedAt);

    int checkin(long taskId, long userId, LocalDateTime checkinAt, String photo,
                BigDecimal hours);

    int addVolunteerHours(long userId, BigDecimal hours, LocalDateTime updatedAt);

    long countMyTasks(long userId);

    List<TaskSignupView> findMyTasks(long userId, long offset, int size);

    /** 时长导出：已签到且未缺勤的任务明细，按时间区间过滤。 */
    List<HoursDetailRow> findHoursDetail(long userId, LocalDateTime from, LocalDateTime toExclusive);

    /** 某任务的报名人明细，供管理员考勤处置。 */
    List<SignupDetailRow> findSignupsByTask(long taskId);

    int markAbsent(long taskId, long userId, LocalDateTime updatedAt);

    List<Boolean> recentAbsentFlags(long userId);

    int updateVolunteerStatus(long userId, String status, LocalDateTime updatedAt);

    /** 被暂停接单（SUSPENDED）的志愿者名单，供管理员恢复。 */
    List<SuspendedVolunteerRow> findSuspendedVolunteers();
}
