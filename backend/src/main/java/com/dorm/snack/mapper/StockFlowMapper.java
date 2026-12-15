package com.dorm.snack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dorm.snack.entity.StockFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StockFlowMapper extends BaseMapper<StockFlow> {

    @Select("SELECT f.*, p.name AS product_name FROM stock_flow f LEFT JOIN product p ON p.id = f.product_id " +
            "ORDER BY f.id DESC LIMIT #{limit}")
    List<Map<String, Object>> recentWithProduct(@Param("limit") int limit);
}
