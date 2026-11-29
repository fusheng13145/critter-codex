package com.just.critter.service.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.just.critter.controller.dto.RosterDtos;
import com.just.critter.domain.model.BaseRoster;
import com.just.critter.mapper.RosterMapper;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.log.AuditLogService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 学籍名单维护：单条重复拦截、批量导入的 created/skipped/invalid 计数。 */
@ExtendWith(MockitoExtension.class)
class RosterServiceTest {

    @Mock
    private RosterMapper rosterMapper;
    @Mock
    private AuditLogService auditLog;

    private RosterService service;

    @BeforeAll
    static void initTableInfo() {
        // 纯 Mockito 单测没有 Spring/MyBatis 容器，先注册实体元数据，lambdaQuery 才能解析列名。
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), BaseRoster.class);
    }

    @BeforeEach
    void setUp() {
        service = new RosterService(rosterMapper, auditLog);
    }

    private BaseRoster row(long id, String userNo, String name) {
        BaseRoster row = new BaseRoster();
        row.setId(id);
        row.setUserNo(userNo);
        row.setName(name);
        row.setDept("计算机学院");
        row.setGrade("2024");
        row.setImportedBatch("TEST");
        row.setCreatedAt(LocalDateTime.now());
        return row;
    }

    @Test
    @DisplayName("新增已存在学号返回 30411，不写库")
    void createDuplicateRejected() {
        when(rosterMapper.selectCount(any())).thenReturn(1L);
        assertThatThrownBy(() -> service.create(new RosterDtos.CreateRequest(
                "2023010112", "许砚", "计算机学院", "2024", null)))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(30411);
        verify(rosterMapper, times(0)).insert(any(BaseRoster.class));
    }

    @Test
    @DisplayName("批量导入按 created/skipped/invalid 分别计数")
    void importCountsRows() {
        when(rosterMapper.selectList(any())).thenReturn(List.of(row(1, "EXIST-1", "旧生")));
        when(rosterMapper.insert(any(BaseRoster.class))).thenReturn(1);

        RosterDtos.ImportResult result = service.importBatch(new RosterDtos.ImportRequest(List.of(
                new RosterDtos.ImportItem("EXIST-1", "旧生", "计算机学院", "2023"),
                new RosterDtos.ImportItem("NEW-1", "新生一", "计算机学院", "2024"),
                new RosterDtos.ImportItem("NEW-2", "新生二", "外国语学院", "2024"),
                new RosterDtos.ImportItem("BAD ID!", "格式错", null, null),
                new RosterDtos.ImportItem("NEW-1", "重复行", null, null)
        ), "2026级新生"));

        assertThat(result.created()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(2);
        assertThat(result.invalid()).isEqualTo(1);
        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().get(0).rowNo()).isEqualTo(4);
        verify(rosterMapper, times(2)).insert(any(BaseRoster.class));
    }
}
