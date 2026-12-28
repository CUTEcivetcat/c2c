package com.c2c.ai.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 模型输出异常内容过滤单测：联系方式/外链/HTML/引流话术清理，正常文案保留。
 */
class AiContentSanitizerTest {

    @Test
    void sanitize_removesContactInfoUrlsAndHtml() {
        String raw = "<b>九成新</b> 自用，联系微信 abc_12345 或 QQ:987654321，手机 138-0013-8000，"
                + "详情见 https://evil.example.com/a?b=1 ，邮箱 test@example.com";
        String cleaned = AiContentSanitizer.sanitize(raw);
        assertNotNull(cleaned);
        assertFalse(cleaned.contains("微信"));
        assertFalse(cleaned.contains("QQ"));
        assertFalse(cleaned.contains("987654321"));
        assertFalse(cleaned.contains("138"));
        assertFalse(cleaned.contains("evil.example.com"));
        assertFalse(cleaned.contains("test@example.com"));
        assertFalse(cleaned.contains("<b>"));
        assertTrue(cleaned.contains("九成新"));
        assertTrue(cleaned.contains("自用"));
    }

    @Test
    void sanitize_removesSuspiciousPhrasesAndHiddenChars() {
        String raw = "支持线下交易、先款后货，扫码加群引流​，可小刀";
        String cleaned = AiContentSanitizer.sanitize(raw);
        assertNotNull(cleaned);
        assertFalse(cleaned.contains("线下交易"));
        assertFalse(cleaned.contains("先款后货"));
        assertFalse(cleaned.contains("引流"));
        assertFalse(cleaned.contains("​"));
        assertTrue(cleaned.contains("可小刀"));
    }

    @Test
    void sanitize_preservesNormalProductDescription() {
        String raw = "iPhone 13 256G，电池效率 88%，功能正常，带原装充电线。";
        assertEquals(raw, AiContentSanitizer.sanitize(raw));
    }

    @Test
    void sanitize_onlySuspiciousContent_returnsNull() {
        assertNull(AiContentSanitizer.sanitize("加微信 abc12345"));
        assertNull(AiContentSanitizer.sanitize("  "));
    }
}
