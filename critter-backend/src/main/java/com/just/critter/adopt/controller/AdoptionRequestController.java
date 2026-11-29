package com.just.critter.adopt.controller;

import com.just.critter.adopt.service.AdoptionRequestService;
import com.just.critter.adopt.service.RequestView;
import com.just.critter.support.api.PageQuery;
import com.just.critter.support.api.PageResult;
import com.just.critter.support.api.Result;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.support.security.AuthContext;
import com.just.critter.support.security.CurrentUser;
import com.just.critter.support.security.RequireRoles;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 离校领养申请与回访接口。身份只从鉴权上下文读取。
 */
@RestController
@RequestMapping("/api/v1/adoption-requests")
public class AdoptionRequestController {

    private final AdoptionRequestService service;

    public AdoptionRequestController(AdoptionRequestService service) {
        this.service = service;
    }

    @PostMapping
    @RequireRoles({"ADOPTER", "VOLUNTEER"})
    public Result<RequestView> create(@Valid @RequestBody AdoptionRequestSubmitRequest request) {
        CurrentUser user = requireApplicant();
        return Result.ok(service.submit(request.toCommand(), user.id()));
    }

    @GetMapping("/mine")
    public Result<PageResult<RequestView>> mine(@RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        long userId = AuthContext.require().id();
        return Result.ok(service.mine(userId, status, new PageQuery(page, size)));
    }

    @GetMapping
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<PageResult<RequestView>> list(@RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.list(status, new PageQuery(page, size)));
    }

    @GetMapping("/{no}")
    public Result<RequestView> detail(@PathVariable String no) {
        CurrentUser user = AuthContext.require();
        return Result.ok(service.detail(no, user.id(), isAdmin(user)));
    }

    @PutMapping("/{no}/audit")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<RequestView> audit(@PathVariable String no,
                                    @Valid @RequestBody AdoptionRequestAuditRequest request) {
        long auditorId = AuthContext.require().id();
        return Result.ok(service.audit(no, Boolean.TRUE.equals(request.approve()),
                request.reason(), auditorId));
    }

    @PutMapping("/{no}/adopt")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<RequestView> adopt(@PathVariable String no) {
        long operatorId = AuthContext.require().id();
        return Result.ok(service.confirmAdopted(no, operatorId));
    }

    @PostMapping("/{no}/revisit")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<RequestView> revisit(@PathVariable String no,
                                      @Valid @RequestBody AdoptionRevisitRequest request) {
        long reporterId = AuthContext.require().id();
        return Result.ok(service.addRevisit(no, request.visitedLocal(), request.note(), reporterId));
    }

    private boolean isAdmin(CurrentUser user) {
        return user.isAdmin() || user.isSystemAdmin();
    }

    /** 离校领养申请同样只对 ADOPTER / VOLUNTEER 叠加身份开放；拦截器之外再显式校验一次。 */
    private CurrentUser requireApplicant() {
        CurrentUser user = AuthContext.require();
        if (!user.hasRole("ADOPTER") && !user.hasRole("VOLUNTEER")) {
            throw new BusinessException(ErrorCode.ROLE_MISMATCH);
        }
        return user;
    }
}
