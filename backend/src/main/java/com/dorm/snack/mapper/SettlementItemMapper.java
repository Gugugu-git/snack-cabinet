package com.dorm.snack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dorm.snack.entity.SettlementItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SettlementItemMapper extends BaseMapper<SettlementItem> {

    @Select("SELECT si.id, si.settlement_id AS settlementId, si.user_id AS userId, si.nickname, " +
            "si.share_ratio AS shareRatio, si.amount, si.remark, s.period, s.status, s.settlement_no AS settlementNo " +
            "FROM settlement_item si JOIN settlement s ON s.id = si.settlement_id " +
            "WHERE si.user_id = #{userId} ORDER BY s.period DESC")
    List<Map<String, Object>> selectByUser(@Param("userId") Long userId);
}
