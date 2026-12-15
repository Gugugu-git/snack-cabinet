package com.dorm.snack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dorm.snack.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    @Select("SELECT * FROM product WHERE deleted = 0 AND stock <= stock_threshold ORDER BY stock ASC")
    List<Product> selectLowStock();

    /**
     * 数据库层乐观锁扣减：stock >= qty 时才允许扣减，作为 Redis 预扣后的最终一致性保障。
     */
    @Update("UPDATE product SET stock = stock - #{qty}, sales_count = sales_count + #{qty}, " +
            "version = version + 1, updated_at = NOW() WHERE id = #{id} AND stock >= #{qty} AND deleted = 0")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("UPDATE product SET stock = stock + #{qty}, sales_count = GREATEST(sales_count - #{qty}, 0), " +
            "version = version + 1, updated_at = NOW() WHERE id = #{id}")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("UPDATE product SET stock = stock + #{qty}, version = version + 1, updated_at = NOW() WHERE id = #{id}")
    int replenishStock(@Param("id") Long id, @Param("qty") int qty);
}
