package com.just.critter.adopt.controller;

import com.just.critter.adopt.service.AdoptionVisitService;
import com.just.critter.adopt.service.AdoptionVisitView;
import com.just.critter.support.api.Result;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 认养人探视预约接口。身份只从鉴权上下文读取。
 */
@RestController
@RequestMapping("/api/v1/adoptions/{no}/visit-requests")
public class AdoptionVisitController {

    private final AdoptionVisitService service;

    public AdoptionVisitController(AdoptionVisitService service) {
        this.service = service;
    }

    @PostMapping
    public Result<AdoptionVisitView> create(@PathVariable String no,
                                            @Valid @RequestBody VisitCreateRequest request) {
    CurrentUser user = AuthContext.require();
        return Result.ok(service.create(no, user.id(), request.plannedLocal(), request.note()));
    }

    @GetMapping
    public Result<List<AdoptionVisitView>> list(@PathVariable String no) {
        CurrentUser user = AuthContext.require();
        return Result.ok(service.list(no, user.id(), isAdmin(user)));
    }

    @PutMapping("/{visitId}/decision")
    @RequireRoles({"ANIMAL_ADMIN"})
    public Result<Void> decide(@PathVariable String no,
                               @PathVariable long visitId,
                               @Valid @RequestBody VisitDecisionRequest request) {
        long reviewerId = AuthContext.require().id();
        service.decide(no, visitId, Boolean.TRUE.equals(request.approve()), request.reviewNote(), reviewerId);
        return Result.ok();
    }

    private boolean isAdmin(CurrentUser user) {
        return user.isAdmin() || user.isSystemAdmin();
    }
}
