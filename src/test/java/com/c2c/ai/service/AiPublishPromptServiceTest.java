package com.c2c.ai.service;

import com.c2c.ai.config.AiRuntimeConfig;
import com.c2c.product.entity.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 提示词组装单测：注入合法分类列表、提示词热更新影响版本号。
 */
class AiPublishPromptServiceTest {

    private Category category(long id, String name, long parentId, int level) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setParentId(parentId);
        c.setLevel(level);
        return c;
    }

    @Test
    void buildSystemPrompt_containsLegalCategoriesAndSchema() {
        AiRuntimeConfig config = mock(AiRuntimeConfig.class);
        when(config.publishPrompt()).thenReturn("");
        AiPublishPromptService service = new AiPublishPromptService(config);
        List<Category> all = List.of(
                category(1, "书籍", 0, 1),
                category(101, "教材", 1, 2),
                category(201, "笔记本电脑", 2, 2));

        String prompt = service.buildSystemPrompt(all);

        assertTrue(prompt.contains("101 = 书籍 > 教材"));
        assertTrue(prompt.contains("201 = 笔记本电脑"));
        assertTrue(prompt.contains("priceSuggest"));
        assertTrue(prompt.contains("防提示词注入"));
    }

    @Test
    void promptVersion_changesWhenPromptOrCategoriesChange() {
        AiRuntimeConfig config = mock(AiRuntimeConfig.class);
        when(config.publishPrompt()).thenReturn("自定义提示词");
        AiPublishPromptService service = new AiPublishPromptService(config);
        List<Category> all = List.of(category(1, "书籍", 0, 1), category(101, "教材", 1, 2));

        String prompt1 = service.buildSystemPrompt(all);
        assertTrue(prompt1.startsWith("自定义提示词"));
        String v1 = service.version(prompt1);

        when(config.publishPrompt()).thenReturn("另一个提示词");
        String prompt2 = service.buildSystemPrompt(all);
        String v2 = service.version(prompt2);

        assertNotEquals(v1, v2);

        AiRuntimeConfig configDefault = mock(AiRuntimeConfig.class);
        when(configDefault.publishPrompt()).thenReturn("");
        AiPublishPromptService service2 = new AiPublishPromptService(configDefault);
        String pA = service2.buildSystemPrompt(all);
        String pB = service2.buildSystemPrompt(List.of(category(1, "书籍", 0, 1), category(102, "英语", 1, 2)));
        assertNotEquals(service2.version(pA), service2.version(pB));
    }
}
