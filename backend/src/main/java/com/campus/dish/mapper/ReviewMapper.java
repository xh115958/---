package com.campus.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.dish.entity.Review;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface ReviewMapper extends BaseMapper<Review> {

    /**
     * 近 N 天评价数量趋势（按创建日期分组）。
     */
    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS date, COUNT(*) AS `count` "
            + "FROM review WHERE create_time >= #{start} "
            + "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY date")
    List<Map<String, Object>> countByDate(@Param("start") LocalDateTime start);

    /**
     * 评分分布：把综合分四舍五入到 1-5 星（只统计审核通过的评价）。
     */
    @Select("SELECT LEAST(5, GREATEST(1, ROUND(score_overall))) AS score, COUNT(*) AS `count` "
            + "FROM review WHERE status = 1 GROUP BY LEAST(5, GREATEST(1, ROUND(score_overall)))")
    List<Map<String, Object>> scoreDistribution();

    /**
     * 按用户聚合评价数、平均打分（维护 user_taste 画像）。
     */
    @Select("SELECT COUNT(*) AS reviewCount, IFNULL(ROUND(AVG(score_overall), 2), 4.00) AS avgScore "
            + "FROM review WHERE user_id = #{userId}")
    Map<String, Object> aggregateByUser(@Param("userId") Long userId);
}