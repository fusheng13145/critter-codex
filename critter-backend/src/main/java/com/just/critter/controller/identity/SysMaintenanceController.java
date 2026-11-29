package com.just.critter.controller.identity;

import com.just.critter.service.support.MaintenanceService;
import com.just.critter.support.api.Result;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.support.log.AuditLogService;
import com.just.critter.support.security.RequireRoles;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 平台维护入口（FR-SYS-04）：整库备份下载、演示数据重置。
 * 仅系统管理员；重置必须前端二次确认，后端再校验 confirm 标记。
 */
@RestController
@RequestMapping("/api/v1/sys")
public class SysMaintenanceController {

    private final MaintenanceService maintenance;
    private final AuditLogService auditLog;

    public SysMaintenanceController(MaintenanceService maintenance, AuditLogService auditLog) {
        this.maintenance = maintenance;
        this.auditLog = auditLog;
    }

    /** 导出整库 SQL 备份文件供下载。 */
    @GetMapping("/backup")
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public ResponseEntity<byte[]> backup() {
        byte[] bytes = maintenance.backupDatabase();
        String filename = "critter-codex-backup-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".sql";
        auditLog.success("SYS_BACKUP", "sys_database", "backup", null, Map.of("bytes", bytes.length));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        org.springframework.http.ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("application/sql;charset=UTF-8"))
                .body(bytes);
    }

    /** 演示数据重置：回到演示基线，须 confirm=true 二次确认。 */
    @PostMapping("/reset")
    @RequireRoles({"SYS_ADMIN", "SYSTEM_ADMIN"})
    public Result<Void> reset(@RequestBody ResetRequest request) {
        if (request == null || !Boolean.TRUE.equals(request.confirm())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID.getCode(), "重置演示数据需二次确认");
        }
        maintenance.resetDemoData();
        auditLog.success("SYS_RESET_DEMO", "sys_database", "reset", null, Map.of("confirmed", true));
        return Result.ok();
    }

    public record ResetRequest(Boolean confirm) {
    }
}
