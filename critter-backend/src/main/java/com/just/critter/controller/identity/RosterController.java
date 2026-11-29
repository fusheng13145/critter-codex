package com.just.critter.controller.identity;

import com.just.critter.controller.dto.RosterDtos;
import com.just.critter.service.user.RosterService;
import com.just.critter.support.api.PageQuery;
import com.just.critter.support.api.Result;
import com.just.critter.support.security.RequireRoles;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学籍名单维护（后台系统管理员）：注册白名单的查询、单条维护与批量导入。
 * 注册时 AuthService 只校验 user_no，因此这里的写操作必须留审计日志。
 */
@RestController
@RequestMapping("/api/v1/rosters")
public class RosterController {

    private final RosterService rosterService;

    public RosterController(RosterService rosterService) {
        this.rosterService = rosterService;
    }

    @GetMapping
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public Result<RosterDtos.RosterPage> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dept,
            @RequestParam(required = false) String grade,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(rosterService.list(keyword, dept, grade, new PageQuery(page, size)));
    }

    @PostMapping
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public Result<RosterDtos.RosterView> create(@Valid @RequestBody RosterDtos.CreateRequest request) {
        return Result.ok(rosterService.create(request));
    }

    @PutMapping("/{id}")
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public Result<RosterDtos.RosterView> update(@PathVariable long id,
                                                @Valid @RequestBody RosterDtos.UpdateRequest request) {
        return Result.ok(rosterService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public Result<Void> delete(@PathVariable long id) {
        rosterService.delete(id);
        return Result.ok();
    }

    @PostMapping("/import")
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public Result<RosterDtos.ImportResult> importBatch(@Valid @RequestBody RosterDtos.ImportRequest request) {
        return Result.ok(rosterService.importBatch(request));
    }
}
