package com.c2c.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.c2c.product.entity.ProductImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 商品图片数据访问层（MyBatis-Plus Mapper），负责对商品图片表的增删改查操作。
 */
@Mapper
public interface ProductImageMapper extends BaseMapper<ProductImage> {

    /** 校验图片是否属于指定用户已发布的商品（编辑商品时使用历史图片的归属兜底校验） */
    @Select("SELECT COUNT(*) FROM product_image pi JOIN product p ON pi.product_id = p.id "
            + "WHERE pi.url = #{url} AND p.seller_id = #{userId} AND p.is_deleted = 0")
    long countOwnedProductImage(@Param("url") String url, @Param("userId") Long userId);
}



