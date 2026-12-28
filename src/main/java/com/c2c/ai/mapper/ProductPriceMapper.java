package com.c2c.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.c2c.product.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * AI 估价数据源：同分类已售商品历史成交均价、相似在售/已售商品价格（只读复用 product 表）。
 */
@Mapper
public interface ProductPriceMapper extends BaseMapper<Product> {

    /**
     * 查询同分类已售商品（status=3）的历史成交均价与笔数。
     *
     * @return 含 {@code avgPrice}(BigDecimal) 与 {@code cnt}(Long) 的 Map；无数据返回 null
     */
    @Select("SELECT AVG(price) AS avgPrice, COUNT(*) AS cnt " +
            "FROM product WHERE category_id = #{categoryId} AND status = 3 AND price > 0 AND is_deleted = 0")
    Map<String, Object> avgPriceByCategory(@Param("categoryId") Long categoryId);

    /**
     * 相似商品参考价：同分类、在售/已售、成色相同或相邻（差值 ≤ 1），按成色接近度与时间倒序取前 20 条。
     */
    @Select("SELECT price FROM product " +
            "WHERE category_id = #{categoryId} AND status IN (1, 3) AND price > 0 AND is_deleted = 0 " +
            "AND (`condition` = #{condition} OR ABS(`condition` - #{condition}) <= 1) " +
            "ORDER BY ABS(`condition` - #{condition}) ASC, updated_at DESC LIMIT 20")
    List<BigDecimal> similarPrices(@Param("categoryId") Long categoryId,
                                   @Param("condition") Integer condition);
}
