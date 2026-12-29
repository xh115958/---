package com.campus.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.dish.entity.PointLedger;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

public interface PointLedgerMapper extends BaseMapper<PointLedger> {

    /** 统计某用户从 since 起某业务类型累计发放的积分（用于「获赞每日积分上限」判断） */
    @Select("SELECT IFNULL(SUM(change_amount), 0) FROM point_ledger "
            + "WHERE user_id = #{userId} AND biz_type = #{bizType} AND create_time >= #{since}")
    Integer sumSince(@Param("userId") Long userId,
                     @Param("bizType") String bizType,
                     @Param("since") LocalDateTime since);
}