package com.campus.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.dish.entity.Dish;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface DishMapper extends BaseMapper<Dish> {

    /**
     * 按「审核通过（status=1）」的评价重算菜品评分与评价数。
     * 评价提交、审核通过/驳回/隐藏、删除后都必须调用，保持冗余字段一致。
     */
    @Update("""
            UPDATE dish d SET
              d.review_count  = (SELECT COUNT(*) FROM review r WHERE r.dish_id = d.id AND r.status = 1),
              d.score_taste   = (SELECT IFNULL(ROUND(AVG(r.score_taste), 2), 0) FROM review r WHERE r.dish_id = d.id AND r.status = 1),
              d.score_price   = (SELECT IFNULL(ROUND(AVG(r.score_price), 2), 0) FROM review r WHERE r.dish_id = d.id AND r.status = 1),
              d.score_hygiene = (SELECT IFNULL(ROUND(AVG(r.score_hygiene), 2), 0) FROM review r WHERE r.dish_id = d.id AND r.status = 1),
              d.avg_score     = (SELECT IFNULL(ROUND(AVG(r.score_overall), 2), 0) FROM review r WHERE r.dish_id = d.id AND r.status = 1)
            WHERE d.id = #{dishId}
            """)
    int recomputeReviewStats(@Param("dishId") Long dishId);

    /**
     * 按收藏表重算菜品收藏数。
     */
    @Update("""
            UPDATE dish d SET
              d.favorite_count = (SELECT COUNT(*) FROM favorite f WHERE f.dish_id = d.id)
            WHERE d.id = #{dishId}
            """)
    int recomputeFavoriteCount(@Param("dishId") Long dishId);
}