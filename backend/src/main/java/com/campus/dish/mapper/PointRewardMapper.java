package com.campus.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.dish.entity.PointReward;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface PointRewardMapper extends BaseMapper<PointReward> {

    /** 有限库存权益原子扣减 1 件，返回 0 表示已兑完 */
    @Update("UPDATE point_reward SET stock = stock - 1 WHERE id = #{id} AND status = 1 AND stock > 0")
    int decreaseStock(@Param("id") Long id);
}