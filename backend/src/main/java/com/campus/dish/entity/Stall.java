package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 食堂窗口（档口），可通过 ownerId 与商家账号绑定。
 */
@Data
@TableName("stall")
public class Stall {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long canteenId;

    private Long ownerId;

    private String name;

    private String description;

    private String coverImg;

    /** 1 营业 0 关闭 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}