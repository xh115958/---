package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 菜品标签：FLAVOR 口味 / DIET 饮食需求 / CATEGORY 餐类。
 */
@Data
@TableName("tag")
public class Tag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;

    private Integer sort;

    /** 1 启用 0 停用 */
    private Integer status;
}