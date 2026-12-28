package com.c2c.ai.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.c2c.ai.client.SpringAiModelClient;
import com.c2c.ai.config.AiRuntimeConfig;
import com.c2c.ai.dto.AiPublishLogVO;
import com.c2c.ai.entity.AiPublishLog;
import com.c2c.ai.mapper.AiPublishLogMapper;
import com.c2c.product.entity.Category;
import com.c2c.product.mapper.CategoryMapper;
import com.c2c.user.entity.User;
import com.c2c.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/**
 * 管理端 AI 发布日志组装单测：最终品类应返回分类名称而不是仅 ID。
 */
@ExtendWith(MockitoExtension.class)
class AiPublishLogAdminServiceTest {

    @Mock
    private AiPublishLogMapper logMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private AiRuntimeConfig aiRuntimeConfig;
    @Mock
    private SpringAiModelClient springAiModelClient;
    @Mock
    private StringRedisTemplate redisTemplate;

    @InjectMocks
    private AiPublishLogAdminService service;

    @Test
    void listLogs_fillsFinalCategoryName() {
        AiPublishLog row = new AiPublishLog();
        row.setUserId(1L);
        row.setCategoryId(101L);
        row.setPredictedCategoryId(102L);
        row.setFinalCategoryId(103L);
        row.setSource("hybrid");
        row.setCached(0);
        Page<AiPublishLog> raw = new Page<>(1, 10, 1);
        raw.setRecords(List.of(row));
        when(logMapper.selectPage(any(), any())).thenReturn(raw);

        User user = new User();
        user.setId(1L);
        user.setNickname("测试用户");
        when(userMapper.selectBatchIds(anyCollection())).thenReturn(List.of(user));

        Category c101 = category(101L, "书籍");
        Category c102 = category(102L, "考试考证");
        Category c103 = category(103L, "小说杂志");
        when(categoryMapper.selectBatchIds(anyCollection())).thenReturn(List.of(c101, c102, c103));

        Page<AiPublishLogVO> result = service.listLogs(1, 10, null, null, null, null, null, null);

        assertEquals(1, result.getRecords().size());
        AiPublishLogVO vo = result.getRecords().get(0);
        assertEquals(103L, vo.getFinalCategoryId());
        assertEquals("小说杂志", vo.getFinalCategoryName());
    }

    private Category category(Long id, String name) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        return c;
    }
}
