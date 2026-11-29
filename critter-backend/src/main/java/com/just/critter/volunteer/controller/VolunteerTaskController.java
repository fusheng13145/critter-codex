package com.just.critter.volunteer.controller;

import com.just.critter.support.api.PageQuery;
import com.just.critter.support.api.PageResult;
import com.just.critter.support.api.Result;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.support.security.AuthContext;
import com.just.critter.support.security.CurrentUser;
import com.just.critter.volunteer.service.TaskCheckinCommand;
import com.just.critter.volunteer.service.TaskCheckinView;
import com.just.critter.volunteer.service.TaskCommand;
import com.just.critter.volunteer.service.TaskService;
import com.just.critter.volunteer.service.TaskView;
import com.just.critter.volunteer.service.VolunteerHoursExportService;
import com.just.critter.volunteer.service.VolunteerTaskView;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * 志愿任务接口：列表、发布、报名、取消报名、打卡、我的任务。
 */
@RestController
@RequestMapping("/api/v1/tasks")
public class VolunteerTaskController {

    private final TaskService taskService;
    private final VolunteerHoursExportService hoursExport;

    public VolunteerTaskController(TaskService taskService, VolunteerHoursExportService hoursExport) {
        this.taskService = taskService;
        this.hoursExport = hoursExport;
    }

    @GetMapping
    public Result<PageResult<TaskView>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        CurrentUser current = AuthContext.require();
        return Result.ok(taskService.list(status, type, new PageQuery(page, size), current.id()));
    }

    @PostMapping
    public Result<TaskView> create(@RequestBody TaskCreateRequest request) {
        CurrentUser current = requireAdmin();
        TaskCommand command = new TaskCommand(request.title(), request.type(), request.pointId(),
                request.startAt(), request.quota(), request.durationHours(),
                request.description());
        return Result.ok(taskService.create(command, current.id()));
    }

    @PostMapping("/{id}/join")
    public Result<TaskView> join(@PathVariable long id) {
        CurrentUser current = requireVolunteer();
        return Result.ok(taskService.join(id, current.id()));
    }

    /** 取消尚未打卡的报名，释放名额；已打卡/缺勤记录不可撤销。 */
    @DeleteMapping("/{id}/join")
    public Result<TaskView> cancel(@PathVariable long id) {
        CurrentUser current = requireVolunteer();
        return Result.ok(taskService.cancel(id, current.id()));
    }

    @PostMapping("/{id}/checkin")
    public Result<TaskCheckinView> checkin(@PathVariable long id,
                                           @RequestBody TaskCheckinRequest request) {
        CurrentUser current = requireVolunteer();
        return Result.ok(taskService.checkin(id,
                new TaskCheckinCommand(request.photo()), current.id()));
    }

    @GetMapping("/mine")
    public Result<VolunteerTaskView> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        CurrentUser current = requireVolunteer();
        return Result.ok(taskService.mine(current.id(), page, size));
    }

    @GetMapping("/mine/hours/export")
    public ResponseEntity<byte[]> exportHours(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        CurrentUser current = requireVolunteer();
        VolunteerHoursExportService.ExportOutcome outcome =
                hoursExport.export(current.id(), parseDate(from, "from"), parseDate(to, "to"));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(outcome.fileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(outcome.bytes());
    }

    private LocalDate parseDate(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, field + " 需为 yyyy-MM-dd");
        }
    }

    private CurrentUser requireAdmin() {
        CurrentUser current = AuthContext.require();
        if (!current.isAnimalAdmin()) {
            throw new BusinessException(ErrorCode.ROLE_MISMATCH);
        }
        return current;
    }

    private CurrentUser requireVolunteer() {
        CurrentUser current = AuthContext.require();
        if (!current.hasRole("VOLUNTEER")) {
            throw new BusinessException(ErrorCode.ROLE_MISMATCH);
        }
        return current;
    }
}
