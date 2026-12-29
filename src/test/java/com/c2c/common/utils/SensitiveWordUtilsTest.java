package com.c2c.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 敏感词检测工具单元测试：普通命中、大小写/全角/空格绕过、误判边界。
 */
class SensitiveWordUtilsTest {

    @Test
    void hitNormalWord() {
        assertEquals("fuck", SensitiveWordUtils.hit("you are FUCK"));
        assertEquals("操你", SensitiveWordUtils.hit("操你"));
        assertEquals("赌博", SensitiveWordUtils.hit("这是赌博网站"));
        assertEquals("刷好评", SensitiveWordUtils.hit("专业刷好评"));
        assertEquals("加vx", SensitiveWordUtils.hit("加VX聊"));
    }

    @Test
    void hitOpenSourceLexiconWords() {
        assertEquals("爱液", SensitiveWordUtils.hit("测试爱液"));
        assertEquals("炸药", SensitiveWordUtils.hit("制作炸药"));
    }

    @Test
    void hitEvasionVariants() {
        assertEquals("fuck", SensitiveWordUtils.hit("F u C k"));
        assertEquals("加qq", SensitiveWordUtils.hit("加ＱＱ"));
        assertEquals("加微信", SensitiveWordUtils.hit("加 微 信"));
        assertEquals("妈的", SensitiveWordUtils.hit("妈​的"));
    }

    @Test
    void noFalsePositive() {
        assertNull(SensitiveWordUtils.hit("正常昵称abc"));
        assertNull(SensitiveWordUtils.hit("操作员"));
        assertNull(SensitiveWordUtils.hit("滚筒洗衣机"));
        assertNull(SensitiveWordUtils.hit("丝袜"));
        assertNull(SensitiveWordUtils.hit("美腿"));
        assertNull(SensitiveWordUtils.hit("大波浪"));
        assertNull(SensitiveWordUtils.hit("DNA片段"));
        assertNull(SensitiveWordUtils.hit("flash动画"));
        assertNull(SensitiveWordUtils.hit(""));
        assertNull(SensitiveWordUtils.hit(null));
        assertNull(SensitiveWordUtils.hit("   "));
    }
}
