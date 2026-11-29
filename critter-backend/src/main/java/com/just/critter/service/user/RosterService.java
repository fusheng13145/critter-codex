package com.just.critter.service.user;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.just.critter.controller.dto.RosterDtos;
import com.just.critter.domain.model.BaseRoster;
import com.just.critter.mapper.RosterMapper;
import com.just.critter.support.api.PageQuery;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.support.exception.FieldErrorItem;
import com.just.critter.support.log.AuditLogService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 学籍名单维护：注册白名单的唯一维护入口。
 * 名单只影响“能不能注册”，删除已注册学生的名单不会删除账号或令牌。
 */
@Service
public class RosterService {

    private static final Pattern USER_NO_PATTERN = Pattern.compile("^[0-9A-Za-z-]{1,20}$");
    private static final Pattern GRADE_PATTERN = Pattern.compile("^\\d{4}$");
    private static final DateTimeFormatter BATCH_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RosterMapper rosterMapper;
    private final AuditLogService auditLog;

    public RosterService(RosterMapper rosterMapper, AuditLogService auditLog) {
        this.rosterMapper = rosterMapper;
        this.auditLog = auditLog;
    }

    public RosterDtos.RosterPage list(String keyword, String dept, String grade, PageQuery query) {
        PageQuery safe = query.normalized();
        Page<BaseRoster> page = new Page<>(safe.getPage(), safe.getSize());
        IPage<BaseRoster> result = rosterMapper.selectPage(page, Wrappers.<BaseRoster>lambdaQuery()
                .eq(dept != null && !dept.isBlank(), BaseRoster::getDept, trimToNull(dept))
                .eq(grade != null && !grade.isBlank(), BaseRoster::getGrade, trimToNull(grade))
                .and(keyword != null && !keyword.isBlank(), wrapper -> wrapper
                        .like(BaseRoster::getUserNo, keyword.trim())
                        .or().like(BaseRoster::getName, keyword.trim()))
                .orderByDesc(BaseRoster::getId));
        List<RosterDtos.RosterView> items = result.getRecords().stream().map(this::toView).toList();
        return new RosterDtos.RosterPage(items, new RosterDtos.PageMeta(
                safe.getPage(), safe.getSize(), result.getTotal(), result.getPages()));
    }

    @Transactional
    public RosterDtos.RosterView create(RosterDtos.CreateRequest request) {
        String userNo = normalizeUserNo(request.userNo());
        String name = requireName(request.name());
        if (rosterMapper.selectCount(Wrappers.<BaseRoster>lambdaQuery()
                .eq(BaseRoster::getUserNo, userNo)) > 0) {
            throw duplicate(userNo);
        }
        BaseRoster row = new BaseRoster();
        row.setUserNo(userNo);
        row.setName(name);
        row.setDept(trimToNull(request.dept()));
        row.setGrade(trimToNull(request.grade()));
        row.setImportedBatch(batchOrDefault(request.importedBatch()));
        try {
            rosterMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            throw duplicate(userNo);
        }
        BaseRoster saved = rosterMapper.selectById(row.getId());
        auditLog.success("ROSTER_CREATE", "base_roster", userNo, null, snapshot(saved));
        return toView(saved);
    }

    @Transactional
    public RosterDtos.RosterView update(long id, RosterDtos.UpdateRequest request) {
        BaseRoster row = require(id);
        String name = requireName(request.name());
        String dept = trimToNull(request.dept());
        String grade = trimToNull(request.grade());
        Map<String, Object> before = snapshot(row);
        rosterMapper.update(null, Wrappers.<BaseRoster>lambdaUpdate()
                .eq(BaseRoster::getId, id)
                .set(BaseRoster::getName, name)
                .set(BaseRoster::getDept, dept)
                .set(BaseRoster::getGrade, grade));
        BaseRoster saved = rosterMapper.selectById(id);
        auditLog.success("ROSTER_UPDATE", "base_roster", row.getUserNo(), before, snapshot(saved));
        return toView(saved);
    }

    @Transactional
    public void delete(long id) {
        BaseRoster row = require(id);
        rosterMapper.deleteById(id);
        auditLog.success("ROSTER_DELETE", "base_roster", row.getUserNo(), snapshot(row), null);
    }

    /**
     * 批量导入：逐行校验，合法行插入，已存在行计入 skipped，非法行计入 invalid。
     * 单行失败不影响其他行，返回结果让管理员看到第几行需要修。
     */
    @Transactional
    public RosterDtos.ImportResult importBatch(RosterDtos.ImportRequest request) {
        List<RosterDtos.ImportItem> items = request.items() == null ? List.of() : request.items();
        if (items.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID.getCode(), "请至少提供一条名单",
                    List.of(new FieldErrorItem("items", "名单不能为空")));
        }
        if (items.size() > 1000) {
            throw new BusinessException(ErrorCode.PARAM_INVALID.getCode(), "单次最多导入 1000 条",
                    List.of(new FieldErrorItem("items", "单次最多 1000 条")));
        }
        String batch = batchOrDefault(request.importedBatch());
        Set<String> existing = loadExisting(items);
        Set<String> seen = new HashSet<>();
        List<RosterDtos.ImportError> errors = new ArrayList<>();
        int created = 0;
        int skipped = 0;
        int invalid = 0;

        for (int index = 0; index < items.size(); index++) {
            int rowNo = index + 1;
            RosterDtos.ImportItem item = items.get(index);
            String userNo = item == null ? "" : normalizeUserNo(item.userNo());
            String name = item == null ? "" : trimToNull(item.name());
            String reason = validateImportRow(userNo, name, item == null ? null : item.dept(),
                    item == null ? null : item.grade());
            if (reason != null) {
                invalid++;
                errors.add(new RosterDtos.ImportError(rowNo, userNo, reason));
                continue;
            }
            if (existing.contains(userNo) || !seen.add(userNo)) {
                skipped++;
                continue;
            }
            BaseRoster row = new BaseRoster();
            row.setUserNo(userNo);
            row.setName(name);
            row.setDept(trimToNull(item.dept()));
            row.setGrade(trimToNull(item.grade()));
            row.setImportedBatch(batch);
            try {
                rosterMapper.insert(row);
                created++;
            } catch (DuplicateKeyException ex) {
                // 并发导入同一学号时让数据库唯一键兜底，重复行按 skipped 处理。
                skipped++;
            }
        }

        auditLog.success("ROSTER_IMPORT", "base_roster", batch,
                null, Map.of("created", created, "skipped", skipped, "invalid", invalid,
                        "rows", items.size()));
        return new RosterDtos.ImportResult(created, skipped, invalid, errors);
    }

    private Set<String> loadExisting(List<RosterDtos.ImportItem> items) {
        Set<String> candidates = new HashSet<>();
        for (RosterDtos.ImportItem item : items) {
            if (item == null) {
                continue;
            }
            String userNo = normalizeUserNo(item.userNo());
            if (!userNo.isBlank()) {
                candidates.add(userNo);
            }
        }
        if (candidates.isEmpty()) {
            return Set.of();
        }
        List<String> list = new ArrayList<>(candidates);
        Set<String> existing = new HashSet<>();
        // in 查询按 500 一段，避免一次导入很大时 SQL 过长。
        for (int from = 0; from < list.size(); from += 500) {
            List<String> chunk = list.subList(from, Math.min(from + 500, list.size()));
            rosterMapper.selectList(Wrappers.<BaseRoster>lambdaQuery()
                            .in(BaseRoster::getUserNo, chunk)
                            .select(BaseRoster::getUserNo))
                    .forEach(row -> existing.add(row.getUserNo()));
        }
        return existing;
    }

    private String validateImportRow(String userNo, String name, String dept, String grade) {
        if (!USER_NO_PATTERN.matcher(userNo).matches()) {
            return "学号需为 1—20 位数字、字母或连字符";
        }
        if (name == null) {
            return "姓名不能为空";
        }
        if (name.length() > 32) {
            return "姓名过长";
        }
        if (dept != null && dept.trim().length() > 64) {
            return "学院名称过长";
        }
        if (grade != null && !grade.trim().isEmpty() && !GRADE_PATTERN.matcher(grade.trim()).matches()) {
            return "年级需为 4 位数字";
        }
        return null;
    }

    private BaseRoster require(long id) {
        BaseRoster row = rosterMapper.selectById(id);
        if (row == null) {
            throw new BusinessException(ErrorCode.RECORD_NOT_FOUND);
        }
        return row;
    }

    private BusinessException duplicate(String userNo) {
        return new BusinessException(ErrorCode.CODE_DUPLICATED.getCode(), "该学号已在名单中：" + userNo,
                List.of(new FieldErrorItem("userNo", "该学号已在名单中")));
    }

    private String normalizeUserNo(String value) {
        return value == null ? "" : value.trim();
    }

    private String requireName(String value) {
        String name = trimToNull(value);
        if (name == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID.getCode(), "姓名不能为空",
                    List.of(new FieldErrorItem("name", "姓名不能为空")));
        }
        return name;
    }

    private String batchOrDefault(String value) {
        String batch = trimToNull(value);
        return batch == null ? "MANUAL-" + BATCH_DATE.format(LocalDate.now()) : batch;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private RosterDtos.RosterView toView(BaseRoster row) {
        return new RosterDtos.RosterView(row.getId(), row.getUserNo(), row.getName(), row.getDept(),
                row.getGrade(), row.getImportedBatch(), row.getCreatedAt());
    }

    private Map<String, Object> snapshot(BaseRoster row) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("userNo", row.getUserNo());
        map.put("name", row.getName());
        map.put("dept", row.getDept());
        map.put("grade", row.getGrade());
        map.put("importedBatch", row.getImportedBatch());
        return map;
    }
}
