package com.just.critter.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/** 学籍名单出入参：系统管理员维护注册白名单。 */
public final class RosterDtos {

    private RosterDtos() {
    }

    public record RosterView(
            long id,
            String userNo,
            String name,
            String dept,
            String grade,
            String importedBatch,
            LocalDateTime createdAt) {
    }

    public record RosterPage(List<RosterView> list, PageMeta page) {
    }

    public record PageMeta(int page, int size, long total, long pages) {
    }

    public record CreateRequest(
            @NotBlank(message = "请输入学号")
            @Pattern(regexp = "^[0-9A-Za-z-]{1,20}$", message = "学号需为 1—20 位数字、字母或连字符")
            String userNo,
            @NotBlank(message = "请输入姓名")
            @Size(max = 32, message = "姓名过长")
            String name,
            @Size(max = 64, message = "学院名称过长")
            String dept,
            @Pattern(regexp = "^$|^\\d{4}$", message = "年级需为 4 位数字")
            String grade,
            @Size(max = 32, message = "批次名称过长")
            String importedBatch) {
    }

    public record UpdateRequest(
            @NotBlank(message = "请输入姓名")
            @Size(max = 32, message = "姓名过长")
            String name,
            @Size(max = 64, message = "学院名称过长")
            String dept,
            @Pattern(regexp = "^$|^\\d{4}$", message = "年级需为 4 位数字")
            String grade) {
    }

    public record ImportItem(String userNo, String name, String dept, String grade) {
    }

    public record ImportRequest(
            @NotEmpty(message = "请至少提供一条名单")
            @Size(max = 1000, message = "单次最多导入 1000 条")
            List<ImportItem> items,
            @Size(max = 32, message = "批次名称过长")
            String importedBatch) {
    }

    public record ImportError(int rowNo, String userNo, String reason) {
    }

    /** created / skipped / invalid：成功新增、已存在跳过、校验失败。 */
    public record ImportResult(int created, int skipped, int invalid, List<ImportError> errors) {
    }
}
