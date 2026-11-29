package com.just.critter.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 数据字典：表单下拉的唯一来源，后台改一条前端立即生效（不重启、不清缓存）。
 */
@Data
@TableName("sys_dict")
public class SysDict {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String dictType;

    private String dictKey;

    private String dictLabel;

    /** 适用动物类别 CAT/DOG/OTHER；NULL 表示通用，各类别均可使用。 */
    private String category;

    private Integer sortNo;

    private Boolean enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
