package com.c2c.ai.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 模型输出容错解析：把多模态模型返回的 JSON 转为结构化结果。
 *
 * <p>单独字段缺失/类型非法时只把该字段置空（由上层做字段级回退），
 * 不会因为单个字段导致整个模型结果作废；只有完全找不到可解析的 JSON 对象时才返回 null。
 * 同时对长度、数值范围、成色枚举、列表项做清洗，过滤明显异常内容。</p>
 */
@Slf4j
@Component
public class AiPublishModelParser {

    private static final int MAX_TITLE_LENGTH = 60;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int MAX_LIST_ITEMS = 6;
    private static final BigDecimal MAX_PRICE = new BigDecimal("10000000");

    /**
     * 解析模型输出；无法定位 JSON 对象时返回 null（上层按解析失败降级）。
     */
    public ParsedResult parse(String content) {
        if (StrUtil.isBlank(content)) {
            return null;
        }
        String jsonText = extractJsonObject(content);
        if (jsonText == null) {
            log.warn("模型输出中未找到 JSON 对象");
            return null;
        }
        JSONObject json;
        try {
            json = JSONUtil.parseObj(jsonText);
        } catch (Exception e) {
            log.warn("模型输出 JSON 解析失败: {}", e.getMessage());
            return null;
        }
        ParsedResult r = new ParsedResult();
        r.setItemName(cleanText(json, "itemName", 100));
        r.setCategoryId(parseLong(json.get("categoryId")));
        r.setCategoryName(cleanText(json, "categoryName", 50));
        r.setCondition(parseCondition(json.get("condition")));
        r.setVisibleFlaws(parseStringList(json.get("visibleFlaws")));
        r.setAccessories(parseStringList(json.get("accessories")));
        String title = cleanText(json, "title", MAX_TITLE_LENGTH);
        r.setTitle(StrUtil.isBlank(title) ? null : title);
        String desc = cleanText(json, "description", MAX_DESCRIPTION_LENGTH);
        r.setDescription(StrUtil.isBlank(desc) ? null : desc);
        r.setPriceMin(parsePrice(json.get("priceMin")));
        r.setPriceMax(parsePrice(json.get("priceMax")));
        r.setPriceSuggest(parsePrice(json.get("priceSuggest")));
        r.setConfidence(parseConfidence(json.get("confidence")));
        String basis = cleanText(json, "priceBasis", 300);
        r.setPriceBasis(StrUtil.isBlank(basis) ? null : basis);
        normalizePriceFields(r);
        return r;
    }

    /** 从模型文本中提取第一个平衡的 { ... } JSON 对象（兼容 Markdown 代码块与前后说明文字） */
    String extractJsonObject(String content) {
        String s = content.trim();
        int start = s.indexOf('{');
        if (start < 0) {
            return null;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return s.substring(start, i + 1);
                }
            }
        }
        return null;
    }

    private String cleanText(JSONObject json, String key, int maxLen) {
        Object raw = json.get(key);
        if (raw == null) {
            return null;
        }
        String s = String.valueOf(raw).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        // 去除控制字符与联系方式/链接/引流等异常内容
        s = s.replaceAll("[\\p{Cntrl}&&[^\\n\\r\\t]]", "").trim();
        s = AiContentSanitizer.sanitize(s);
        if (s == null) {
            return null;
        }
        if (s.length() > maxLen) {
            s = s.substring(0, maxLen).trim();
        }
        return s.isEmpty() ? null : s;
    }

    private Long parseLong(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number n) {
            return n.longValue();
        }
        String s = String.valueOf(raw).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        try {
            return new BigDecimal(s).longValue();
        } catch (Exception e) {
            return null;
        }
    }

    /** 成色：支持数字 1~4、数字字符串，以及常见中文成色描述 */
    Integer parseCondition(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number n) {
            int v = n.intValue();
            return v >= 1 && v <= 4 ? v : null;
        }
        String s = String.valueOf(raw).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return null;
        }
        try {
            int v = (int) Double.parseDouble(s);
            if (v >= 1 && v <= 4) {
                return v;
            }
        } catch (Exception ignored) {
            // 非数字，按中文关键词映射
        }
        if (s.contains("全新") && !s.contains("几乎")) {
            return 1;
        }
        if (s.contains("几乎全新") || s.contains("99新") || s.contains("9成新") || s.contains("九成新")) {
            return 2;
        }
        if (s.contains("轻微") || s.contains("8成新") || s.contains("八成新") || s.contains("95新")) {
            return 3;
        }
        if (s.contains("明显") || s.contains("7成新") || s.contains("七成新") || s.contains("破损")) {
            return 4;
        }
        return null;
    }

    /** 列表字段：接受数组或逗号/顿号分隔字符串；单条裁剪并限制条数 */
    List<String> parseStringList(Object raw) {
        List<String> result = new ArrayList<>();
        if (raw == null) {
            return result;
        }
        List<String> items = new ArrayList<>();
        if (raw instanceof JSONArray arr) {
            for (Object o : arr) {
                if (o != null) {
                    items.add(String.valueOf(o));
                }
            }
        } else if (raw instanceof Iterable<?> it) {
            for (Object o : it) {
                if (o != null) {
                    items.add(String.valueOf(o));
                }
            }
        } else if (raw instanceof CharSequence) {
            String s = String.valueOf(raw).trim();
            if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) {
                for (String part : s.split("[,，、;；\\n]+")) {
                    items.add(part);
                }
            }
        } else {
            // 数字/布尔/对象等非法类型：忽略该字段，不影响其他字段
            return result;
        }
        for (String item : items) {
            String cleaned = item == null ? "" : item.replaceAll("[\\p{Cntrl}]", "").trim();
            cleaned = AiContentSanitizer.sanitize(cleaned);
            if (cleaned == null || "无".equals(cleaned) || "none".equalsIgnoreCase(cleaned)) {
                continue;
            }
            if (cleaned.length() > 40) {
                cleaned = cleaned.substring(0, 40).trim();
            }
            if (!result.contains(cleaned)) {
                result.add(cleaned);
            }
            if (result.size() >= MAX_LIST_ITEMS) {
                break;
            }
        }
        return result;
    }

    /** 价格：接受数字或数字字符串（去掉 ¥/元/逗号），必须为正且不超过上限 */
    BigDecimal parsePrice(Object raw) {
        if (raw == null) {
            return null;
        }
        BigDecimal value;
        if (raw instanceof Number n) {
            value = new BigDecimal(n.toString());
        } else {
            String s = String.valueOf(raw).trim()
                    .replace("¥", "").replace("￥", "").replace("元", "")
                    .replace(",", "").replace(" ", "");
            if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
                return null;
            }
            try {
                value = new BigDecimal(s);
            } catch (Exception e) {
                return null;
            }
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(MAX_PRICE) > 0) {
            return null;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** 置信度：接受 0~1 小数或 0~100 百分数，越界截断；非法返回 null */
    BigDecimal parseConfidence(Object raw) {
        if (raw == null) {
            return null;
        }
        BigDecimal value;
        try {
            if (raw instanceof Number n) {
                value = new BigDecimal(n.toString());
            } else {
                String s = String.valueOf(raw).trim().replace("%", "");
                if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
                    return null;
                }
                value = new BigDecimal(s);
            }
        } catch (Exception e) {
            return null;
        }
        if (value.compareTo(BigDecimal.ONE) > 0 && value.compareTo(new BigDecimal("100")) <= 0) {
            value = value.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            value = BigDecimal.ZERO;
        }
        if (value.compareTo(BigDecimal.ONE) > 0) {
            value = BigDecimal.ONE;
        }
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    /** 价格字段内部自洽：补建议价、交换倒置的上下限 */
    private void normalizePriceFields(ParsedResult r) {
        BigDecimal min = r.getPriceMin();
        BigDecimal max = r.getPriceMax();
        BigDecimal suggest = r.getPriceSuggest();
        if (min != null && max != null && min.compareTo(max) > 0) {
            r.setPriceMin(max);
            r.setPriceMax(min);
            min = r.getPriceMin();
            max = r.getPriceMax();
        }
        if (suggest == null && min != null && max != null) {
            r.setPriceSuggest(min.add(max).divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP));
            suggest = r.getPriceSuggest();
        }
        if (suggest != null) {
            if (min == null) {
                r.setPriceMin(suggest);
                min = suggest;
            }
            if (max == null) {
                r.setPriceMax(suggest);
                max = suggest;
            }
            if (suggest.compareTo(min) < 0) {
                r.setPriceSuggest(min);
            } else if (suggest.compareTo(max) > 0) {
                r.setPriceSuggest(max);
            }
        }
    }

    /** 模型结构化输出（各字段允许为 null，由上层字段级回退） */
    @Data
    public static class ParsedResult {
        private String itemName;
        private Long categoryId;
        private String categoryName;
        private Integer condition;
        private List<String> visibleFlaws = new ArrayList<>();
        private List<String> accessories = new ArrayList<>();
        private String title;
        private String description;
        private BigDecimal priceMin;
        private BigDecimal priceMax;
        private BigDecimal priceSuggest;
        private BigDecimal confidence;
        private String priceBasis;

        /** 是否存在任何可用于展示的有效字段 */
        public boolean hasAnyContent() {
            return StrUtil.isNotBlank(itemName) || StrUtil.isNotBlank(title) || StrUtil.isNotBlank(description)
                    || categoryId != null || StrUtil.isNotBlank(categoryName)
                    || priceSuggest != null || priceMin != null || priceMax != null
                    || !visibleFlaws.isEmpty() || !accessories.isEmpty();
        }
    }
}
