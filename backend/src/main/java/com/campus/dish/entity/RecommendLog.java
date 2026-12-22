package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推荐记录：strategy 为 CONTENT / CF / HOT / RULE；
 * 用户反馈（点击/不感兴趣）也写入本表，strategy = FEEDBACK，score > 0 点击、< 0 不感兴趣。
 */
@Data
@TableName("recommend_log")
public class RecommendLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long dishId;

    private String strategy;

    private Double score;

    private String reason;

    /** 曝光是否被点击：1 是 0 否（仅策略曝光行有效，FEEDBACK 行固定为 0） */
    private Integer clicked;

    private LocalDateTime clickedTime;

    private LocalDateTime createTime;
}