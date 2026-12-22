package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 食堂。
 */
@Data
@TableName("canteen")
public class Canteen {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String address;

    private Integer floor;

    private LocalTime openTime;

    private LocalTime closeTime;

    private String coverImg;

    private String description;

    private Integer sort;

    /** 1 营业 0 停业 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}