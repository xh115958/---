package com.campus.dish.service;

import com.campus.dish.entity.UserTaste;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.UserTasteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 统计字段同步：保证 dish 的评分/评价数/收藏数、user_taste 的评价次数/平均打分与明细表一致。
 * 评价新增、修改、删除、审核通过/拒绝/隐藏，以及收藏增删后都要调用。
 */
@Service
@RequiredArgsConstructor
public class StatsSyncService {

    private final DishMapper dishMapper;
    private final ReviewMapper reviewMapper;
    private final UserTasteMapper userTasteMapper;

    /** 重算菜品：review_count / score_taste / score_price / score_hygiene / avg_score（只统计 status=1） */
    public void syncDishReviewStats(Long dishId) {
        if (dishId != null) {
            dishMapper.recomputeReviewStats(dishId);
        }
    }

    /** 重算菜品：favorite_count */
    public void syncDishFavoriteCount(Long dishId) {
        if (dishId != null) {
            dishMapper.recomputeFavoriteCount(dishId);
        }
    }

    /** 重算用户画像：review_count / avg_score_given（以全部评价为准） */
    public void syncUserTaste(Long userId) {
        if (userId == null) {
            return;
        }
        Map<String, Object> agg = reviewMapper.aggregateByUser(userId);
        int count = 0;
        BigDecimal avg = new BigDecimal("4.00");
        if (agg != null) {
            Object c = agg.get("reviewCount");
            Object a = agg.get("avgScore");
            if (c == null) {
                c = agg.get("reviewcount");
            }
            if (a == null) {
                a = agg.get("avgscore");
            }
            if (c instanceof Number n) {
                count = n.intValue();
            }
            if (a != null) {
                avg = new BigDecimal(a.toString()).setScale(2, java.math.RoundingMode.HALF_UP);
            }
        }

        UserTaste taste = userTasteMapper.selectById(userId);
        if (taste == null) {
            UserTaste init = new UserTaste();
            init.setUserId(userId);
            init.setSpicyPref(1);
            init.setPriceMin(new BigDecimal("5.00"));
            init.setPriceMax(new BigDecimal("20.00"));
            init.setPreferTags("");
            init.setAvgScoreGiven(avg);
            init.setReviewCount(count);
            userTasteMapper.insert(init);
        } else {
            UserTaste update = new UserTaste();
            update.setUserId(userId);
            update.setAvgScoreGiven(avg);
            update.setReviewCount(count);
            userTasteMapper.updateById(update);
        }
    }
}