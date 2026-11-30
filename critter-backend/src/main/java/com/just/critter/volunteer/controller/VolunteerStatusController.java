package com.just.critter.volunteer.controller;

import com.just.critter.support.api.Result;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.support.security.AuthContext;
import com.just.critter.support.security.CurrentUser;
import com.just.critter.support.security.RequireRoles;
import com.just.critter.volunteer.service.ScheduleView;
import com.just.critter.volunteer.service.SignupDetailView;
import com.just.critter.volunteer.service.SuspendedVolunteerView;
import com.just.critter.volunteer.service.VolunteerStatusService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 志愿者考勤处置、申诉恢复与周排班接口。
 */
@RestController
@RequestMapping("/api/v1")
public class VolunteerStatusController {

    private final VolunteerStatusService service;

    public VolunteerStatusController(VolunteerStatusService service) {
        this.service = service;
    }

    @GetMapping("/tasks/{id}/signups")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<List<SignupDetailView>> listSignups(@PathVariable long id) {
        return Result.ok(service.listSignups(id));
    }

    @PostMapping("/tasks/{id}/absent")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<Void> markAbsent(@PathVariable long id,
                                    @RequestBody(required = false) AbsentRequest request) {
        CurrentUser operator = AuthContext.require();
        if (request == null || request.userId() == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "请选择要标记缺勤的报名人");
        }
        service.markAbsent(id, request.userId(), operator.id());
        return Result.ok();
    }

    @PostMapping("/volunteer/appeal")
    @RequireRoles({"VOLUNTEER"})
    public Result<Void> appeal() {
        CurrentUser current = AuthContext.require();
        service.appeal(current.id());
        return Result.ok();
    }

    @PutMapping("/volunteer/{userId}/restore")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<Void> restore(@PathVariable long userId) {
        CurrentUser admin = AuthContext.require();
        service.restore(userId, admin.id());
        return Result.ok();
    }

    @GetMapping("/volunteer/suspended")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<List<SuspendedVolunteerView>> listSuspended() {
        return Result.ok(service.listSuspended());
    }

    @GetMapping("/volunteer/schedule")
    @RequireRoles({"VOLUNTEER"})
    public Result<List<ScheduleView>> listSchedule(@RequestParam(required = false) LocalDate weekStart) {
        CurrentUser current = AuthContext.require();
        return Result.ok(service.listSchedule(current.id(), weekStart));
    }

    @PutMapping("/volunteer/schedule")
    @RequireRoles({"VOLUNTEER"})
    public Result<Void> saveSchedule(@Valid @RequestBody SaveScheduleRequest request) {
        CurrentUser current = AuthContext.require();
        service.saveSchedule(current.id(), request.weekStart(), request.slots(), request.note());
        return Result.ok();
    }

    public record SaveScheduleRequest(
            LocalDate weekStart,
            List<String> slots,
            String note) {
    }

    public record AbsentRequest(Long userId) {
    }
}
