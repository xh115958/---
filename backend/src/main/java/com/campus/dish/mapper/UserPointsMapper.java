package com.campus.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.dish.entity.UserPoints;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserPointsMapper extends BaseMapper<UserPoints> {

    /** 行锁读取账户，保证发放/扣减/兑换串行执行，避免并发超扣或余额覆盖 */
    @Select("SELECT * FROM user_points WHERE user_id = #{userId} FOR UPDATE")
    UserPoints selectForUpdate(@Param("userId") Long userId);
}