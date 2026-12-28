package com.c2c.ai.service;

import cn.hutool.core.util.StrUtil;

import java.util.regex.Pattern;

/**
 * 模型输出异常内容过滤：在模型返回的文本进入表单前，清理联系方式、外部链接、
 * HTML 标签与常见站外引流/违规话术，避免模型被图片内容或提示词注入后输出不安全内容。
 *
 * <p>采用保守规则：只移除明确的联系方式/链接/违规短语，不改变正常商品描述语义。</p>
 */
public final class AiContentSanitizer {

    private static final Pattern URL = Pattern.compile("(?i)(?:https?://|www\\.)[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+");
    private static final Pattern EMAIL = Pattern.compile("(?i)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern MOBILE = Pattern.compile("(?<!\\d)1[3-9]\\d[\\s-]?\\d{4}[\\s-]?\\d{4}(?!\\d)");
    private static final Pattern LANDLINE = Pattern.compile("(?<!\\d)0\\d{2,3}[\\s-]?\\d{7,8}(?!\\d)");
    private static final Pattern CONTACT_ID = Pattern.compile(
            "(?i)(?:联系|加我?|私聊|详聊|咨询|添加)?\\s*(?:微信|weixin|wechat|vx|wx|薇信|v信|qq|扣扣)\\s*(?:号|群)?\\s*[:：\\-]?\\s*[A-Za-z0-9_-]{4,20}");
    private static final Pattern CONTACT_SHORT = Pattern.compile(
            "(?i)\\b(?:v|vx|wx|qq)\\s*[:：]\\s*[A-Za-z0-9_-]{4,20}");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]{0,300}>");
    private static final Pattern SCRIPT_STYLE = Pattern.compile("(?is)<(?:script|style)[^>]*>.*?</(?:script|style)>");
    private static final Pattern HIDDEN_CHARS = Pattern.compile("[\\u200B-\\u200D\\uFEFF]");
    private static final Pattern SUSPICIOUS_PHRASE = Pattern.compile(
            "加微信|加我微信|加V|扫码|扫二维码|站外交易|线下交易|线下转账|脱离平台|绕开平台|先款后货|"
                    + "刷单|代写|代考|博彩|赌博|色情|办理贷款|加群引流");

    private AiContentSanitizer() {
    }

    /**
     * 清理文本；过滤后为空返回 null（由上层做字段级回退）。
     */
    public static String sanitize(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String s = HIDDEN_CHARS.matcher(text).replaceAll("");
        s = SCRIPT_STYLE.matcher(s).replaceAll("");
        s = HTML_TAG.matcher(s).replaceAll("");
        s = URL.matcher(s).replaceAll("");
        s = EMAIL.matcher(s).replaceAll("");
        s = MOBILE.matcher(s).replaceAll("");
        s = LANDLINE.matcher(s).replaceAll("");
        s = CONTACT_ID.matcher(s).replaceAll("");
        s = CONTACT_SHORT.matcher(s).replaceAll("");
        s = SUSPICIOUS_PHRASE.matcher(s).replaceAll("");
        // 清理过滤后残留的多余空白与行首行尾标点
        s = s.replaceAll("[ \\t]{2,}", " ");
        s = s.replaceAll("(?m)^[\\s,，。；;:：、|\\-]+", "");
        s = s.replaceAll("[\\s,，；;:：、|\\-]+$", "");
        s = s.replaceAll("\\n{3,}", "\n\n").trim();
        return s.isEmpty() ? null : s;
    }
}
