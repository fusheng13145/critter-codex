package com.just.critter.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.just.critter.domain.model.ProjectSettlement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 结项公示单表 CRUD；project_id 唯一，发布后不允许修改。
 */
@Mapper
public interface ProjectSettlementMapper extends BaseMapper<ProjectSettlement> {

    /**
     * 必须走 BaseMapper.selectOne，使用 MyBatis-Plus 生成的 resultMap，
     * attachments 的 JacksonTypeHandler 才会生效；自定义 @Select 会绕过该映射导致附件读成空。
     */
    default ProjectSettlement selectByProjectId(Long projectId) {
        return selectOne(new LambdaQueryWrapper<ProjectSettlement>()
                .eq(ProjectSettlement::getProjectId, projectId)
                .last("LIMIT 1"));
    }
}
