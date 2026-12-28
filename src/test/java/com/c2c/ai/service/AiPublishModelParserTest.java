package com.c2c.ai.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 模型输出容错解析单测：字段级回退、类型清洗、价格/成色/列表归一化。
 */
class AiPublishModelParserTest {

    private final AiPublishModelParser parser = new AiPublishModelParser();

    @Test
    void parse_markdownFencedJson_extractsAllFields() {
        String content = "```json\n{\n"
                + "  \"itemName\": \"罗技 M330 鼠标\",\n"
                + "  \"categoryId\": 201,\n"
                + "  \"categoryName\": \"笔记本电脑\",\n"
                + "  \"condition\": 2,\n"
                + "  \"visibleFlaws\": [\"边缘轻微磨损\", \"无\"],\n"
                + "  \"accessories\": \"接收器、说明书\",\n"
                + "  \"title\": \"罗技M330无线鼠标 几乎全新\",\n"
                + "  \"description\": \"自用半年，功能正常。\",\n"
                + "  \"priceMin\": \"¥80\",\n"
                + "  \"priceMax\": \"120元\",\n"
                + "  \"priceSuggest\": 99.9,\n"
                + "  \"confidence\": \"85%\",\n"
                + "  \"priceBasis\": \"成色较好，含接收器\"\n"
                + "}\n```";
        AiPublishModelParser.ParsedResult r = parser.parse(content);
        assertNotNull(r);
        assertTrue(r.hasAnyContent());
        assertEquals("罗技 M330 鼠标", r.getItemName());
        assertEquals(201L, r.getCategoryId());
        assertEquals(2, r.getCondition());
        assertEquals(java.util.List.of("边缘轻微磨损"), r.getVisibleFlaws());
        assertEquals(java.util.List.of("接收器", "说明书"), r.getAccessories());
        assertEquals(0, new BigDecimal("80").compareTo(r.getPriceMin()));
        assertEquals(0, new BigDecimal("120").compareTo(r.getPriceMax()));
        assertEquals(0, new BigDecimal("99.90").compareTo(r.getPriceSuggest()));
        assertEquals(0, new BigDecimal("0.8500").compareTo(r.getConfidence()));
    }

    @Test
    void parse_invalidFields_fallbackPerFieldWithoutFailingWhole() {
        String content = "{\"itemName\":\"自行车\",\"condition\":\"未知成色\",\"priceMin\":-5,"
                + "\"priceMax\":\"300\",\"priceSuggest\":\"abc\",\"confidence\":\"oops\","
                + "\"visibleFlaws\":42,\"accessories\":null}";
        AiPublishModelParser.ParsedResult r = parser.parse(content);
        assertNotNull(r);
        assertEquals("自行车", r.getItemName());
        assertNull(r.getCondition());           // 非法成色 → null，由上层默认成色回退
        assertNull(r.getPriceMin());            // 负数价格非法
        assertEquals(0, new BigDecimal("300").compareTo(r.getPriceMax()));
        assertNull(r.getPriceSuggest());
        assertNull(r.getConfidence());
        assertTrue(r.getVisibleFlaws().isEmpty());
        assertTrue(r.getAccessories().isEmpty());
    }

    @Test
    void parse_chineseConditionAndTruncation() {
        String longTitle = "一二三四五六七八九十".repeat(10);
        String content = "{\"condition\":\"9成新\",\"title\":\"" + longTitle + "\",\"categoryId\":\"101\"}";
        AiPublishModelParser.ParsedResult r = parser.parse(content);
        assertNotNull(r);
        assertEquals(2, r.getCondition());
        assertEquals(101L, r.getCategoryId());
        assertEquals(60, r.getTitle().length());
    }

    @Test
    void parse_swappedRangeAndMissingSuggest_midpointNormalized() {
        String content = "{\"itemName\":\"台灯\",\"priceMin\":150,\"priceMax\":100}";
        AiPublishModelParser.ParsedResult r = parser.parse(content);
        assertNotNull(r);
        assertEquals(0, new BigDecimal("100").compareTo(r.getPriceMin()));
        assertEquals(0, new BigDecimal("150").compareTo(r.getPriceMax()));
        assertEquals(0, new BigDecimal("125").compareTo(r.getPriceSuggest()));
    }

    @Test
    void parse_braceInsideString_balancedExtraction() {
        String content = "说明文字 {\"itemName\":\"杯子\",\"description\":\"描述中带有 } 括号\"} 结束";
        AiPublishModelParser.ParsedResult r = parser.parse(content);
        assertNotNull(r);
        assertEquals("杯子", r.getItemName());
        assertEquals("描述中带有 } 括号", r.getDescription());
    }

    @Test
    void parse_notJson_returnsNull() {
        assertNull(parser.parse("抱歉，我无法识别这张图片"));
        assertNull(parser.parse(""));
        assertNull(parser.parse("{bad json}"));
    }

    @Test
    void parse_abnormalContentFiltered() {
        String content = "{\"itemName\":\"台灯 联系微信 abc12345\",\"title\":\"台灯 <script>alert(1)</script>\","
                + "\"description\":\"自用，详情 https://evil.example.com/x，手机 13800138000\","
                + "\"visibleFlaws\":[\"轻微划痕\",\"加微信 abc12345\"],"
                + "\"accessories\":[\"原装线\",\"QQ:12345678\"]}";
        AiPublishModelParser.ParsedResult r = parser.parse(content);
        assertNotNull(r);
        assertNotNull(r.getItemName());
        assertFalse(r.getItemName().contains("微信"));
        assertFalse(r.getItemName().contains("abc12345"));
        assertNotNull(r.getTitle());
        assertFalse(r.getTitle().contains("<script>"));
        assertFalse(r.getTitle().contains("alert"));
        assertNotNull(r.getDescription());
        assertFalse(r.getDescription().contains("evil.example.com"));
        assertFalse(r.getDescription().contains("13800138000"));
        assertTrue(r.getDescription().contains("自用"));
        assertEquals(java.util.List.of("轻微划痕"), r.getVisibleFlaws());
        assertEquals(java.util.List.of("原装线"), r.getAccessories());
    }
}
