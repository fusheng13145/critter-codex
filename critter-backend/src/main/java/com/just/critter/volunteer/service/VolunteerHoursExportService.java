package com.just.critter.volunteer.service;

import com.just.critter.domain.model.HoursDetailRow;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import com.just.critter.volunteer.repository.TaskRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 志愿时长按学期/日期区间导出（FR-V-03）。只统计已签到且未缺勤的记录，未签到任务不计时长。
 * 明细量小，同步生成 xlsx 直接下载，不走异步任务。
 */
@Service
public class VolunteerHoursExportService {

    private static final Logger log = LoggerFactory.getLogger(VolunteerHoursExportService.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TaskRepository repository;

    public VolunteerHoursExportService(TaskRepository repository) {
        this.repository = repository;
    }

    public record ExportOutcome(byte[] bytes, String fileName) {
    }

    public ExportOutcome export(long userId, LocalDate from, LocalDate to) {
        LocalDateTime fromTime = from == null ? null : from.atStartOfDay();
        LocalDateTime toExclusive = to == null ? null : to.plusDays(1).atStartOfDay();
        List<HoursDetailRow> rows = repository.findHoursDetail(userId, fromTime, toExclusive);

        BigDecimal total = rows.stream()
                .map(row -> row.getHours() == null ? BigDecimal.ZERO : row.getHours())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String fileName = "志愿时长-" + LocalDateTime.now().format(STAMP) + ".xlsx";
        return new ExportOutcome(buildWorkbook(rows, total), fileName);
    }

    private byte[] buildWorkbook(List<HoursDetailRow> rows, BigDecimal total) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("志愿时长");
            CellStyle header = headerStyle(workbook);

            Row head = sheet.createRow(0);
            cell(head, 0, "任务编号", header);
            cell(head, 1, "任务标题", header);
            cell(head, 2, "开始时间", header);
            cell(head, 3, "时长（小时）", header);

            int rowIndex = 1;
            for (HoursDetailRow row : rows) {
                Row data = sheet.createRow(rowIndex++);
                cell(data, 0, row.getTaskNo(), null);
                cell(data, 1, row.getTitle(), null);
                cell(data, 2, row.getStartAt() == null ? "" : row.getStartAt().format(DATE_TIME), null);
                cell(data, 3, row.getHours() == null ? "0" : row.getHours().stripTrailingZeros().toPlainString(), null);
            }

            Row summary = sheet.createRow(rowIndex);
            cell(summary, 0, "合计", header);
            cell(summary, 3, total.stripTrailingZeros().toPlainString(), header);

            sheet.setColumnWidth(0, 20 * 256);
            sheet.setColumnWidth(1, 32 * 256);
            sheet.setColumnWidth(2, 18 * 256);
            sheet.setColumnWidth(3, 14 * 256);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            log.error("生成志愿时长导出失败", ex);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "时长报表生成失败，请稍后重试");
        }
    }

    private static void cell(Row row, int index, String value, CellStyle style) {
        Cell current = row.createCell(index);
        current.setCellValue(value == null ? "" : value);
        if (style != null) {
            current.setCellStyle(style);
        }
    }

    private CellStyle headerStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }
}
