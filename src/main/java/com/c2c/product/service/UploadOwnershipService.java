package com.c2c.product.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.c2c.product.mapper.ProductImageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 上传图片归属服务：上传成功时记录「图片 URL → 上传用户」，
 * 供 AI 辅助发布等能力校验图片归属，防止读取/使用他人上传的图片。
 *
 * <p>Redis 记录 7 天（图片上传后通常很快用于发布）；Redis 不可用或记录过期时
 * 回退查询商品图片表（编辑已有商品时图片归属可由商品卖家确认）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UploadOwnershipService {

    private static final String KEY_PREFIX = "upload:owner:";
    private static final long TTL_DAYS = 7;

    private final StringRedisTemplate redisTemplate;
    private final ProductImageMapper productImageMapper;

    /** 记录图片归属（上传成功后调用；失败不影响上传本身） */
    public void recordOwner(String url, Long userId) {
        if (StrUtil.isBlank(url) || userId == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(ownerKey(url), String.valueOf(userId), TTL_DAYS, TimeUnit.DAYS);
        } catch (Exception e) {
            log.warn("记录图片归属失败（忽略）: url={}, err={}", url, e.getMessage());
        }
    }

    /** 校验图片是否属于当前用户：Redis 归属优先，缺失时回退商品图片表 */
    public boolean isOwner(Long userId, String url) {
        if (userId == null || StrUtil.isBlank(url)) {
            return false;
        }
        try {
            String owner = redisTemplate.opsForValue().get(ownerKey(url));
            if (owner != null) {
                return String.valueOf(userId).equals(owner);
            }
        } catch (Exception e) {
            log.warn("读取图片归属缓存失败，回退数据库校验: {}", e.getMessage());
        }
        try {
            return productImageMapper.countOwnedProductImage(url, userId) > 0;
        } catch (Exception e) {
            log.warn("图片归属数据库校验失败: {}", e.getMessage());
            return false;
        }
    }

    private String ownerKey(String url) {
        return KEY_PREFIX + DigestUtil.md5Hex(url);
    }
}
