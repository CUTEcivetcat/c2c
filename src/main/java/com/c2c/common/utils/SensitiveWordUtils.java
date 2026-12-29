package com.c2c.common.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * 敏感词检测工具（内置简单词库，用于昵称/内容自动审核拦截）。
 * <p>命中即认为含敏感词，由调用方决定拒绝策略。词库可后续扩展为
 * 数据库/配置文件维护。</p>
 *
 * <p>实现要点：</p>
 * <ul>
 *     <li>启动时把词库构建为 Aho-Corasick 自动机，单次扫描 O(文本长度)，词库扩充后性能不退化；</li>
 *     <li>检测前做 NFKC 归一化 + 转小写 + 去除空白/零宽字符，避免全角、大小写、
 *     插入空格等简单绕过。</li>
 * </ul>
 */
public final class SensitiveWordUtils {

    private SensitiveWordUtils() {
    }

    /** 内置敏感词（按场景分组，可按需扩充） */
    private static final List<String> BUILT_IN_WORDS = List.of(
            // 脏话/辱骂
            "fuck", "shit", "bitch", "asshole", "porn",
            "操你", "我操", "卧槽", "他妈", "妈的", "傻逼", "傻b", "煞笔",
            "脑残", "智障", "滚蛋", "滚开", "滚远点", "去死", "贱人", "婊子", "王八蛋",
            // 违法违禁
            "诈骗", "赌博", "赌博网站", "博彩", "六合彩", "洗钱", "套现",
            "高利贷", "裸贷", "假币", "假证", "办证", "代开发票",
            "毒品", "冰毒", "海洛因", "摇头丸", "大麻", "迷药", "迷奸",
            "枪支", "仿真枪", "气枪", "管制刀具",
            "色情", "黄片", "裸聊", "裸照", "约炮", "卖淫", "嫖娼", "招嫖", "援交",
            // 黑产/作弊/平台外导流
            "代写", "代考", "刷单", "刷好评", "刷信誉", "刷销量",
            "接码", "卖微信号", "收微信号", "租微信号",
            "加微信", "加qq", "加vx", "微信同号"
    );

    /**
     * 外部开源词库资源（classpath 下，每行一个词，{@code #} 开头为注释）。
     * 来源与许可证见 resources/sensitive-lexicon/NOTICE.md。
     */
    private static final List<String> LEXICON_RESOURCES = List.of(
            "sensitive-lexicon/porn.txt",
            "sensitive-lexicon/weapons.txt"
    );

    /** 全部词库：内置词 + 开源词库合并去重 */
    private static final List<String> WORDS = loadWords();

    private static final Node ROOT = buildAutomaton();

    /** 自动机节点：next 为字符转移，fail 为失配指针，output 为当前状态可命中的敏感词 */
    private static final class Node {
        final Map<Character, Node> next = new HashMap<>();
        Node fail;
        String word;
        String output;
    }

    private static List<String> loadWords() {
        Set<String> words = new LinkedHashSet<>(BUILT_IN_WORDS);
        ClassLoader loader = SensitiveWordUtils.class.getClassLoader();
        for (String resource : LEXICON_RESOURCES) {
            InputStream stream = loader.getResourceAsStream(resource);
            if (stream == null) {
                throw new IllegalStateException("敏感词库资源不存在: " + resource);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String word = line.trim();
                    if (!word.isEmpty() && !word.startsWith("#")) {
                        words.add(word);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("读取敏感词库失败: " + resource, e);
            }
        }
        return new ArrayList<>(words);
    }

    private static Node buildAutomaton() {
        Node root = new Node();
        root.fail = null;

        // 1. 构建 Trie
        for (String raw : WORDS) {
            String word = normalize(raw);
            if (word.isEmpty()) {
                continue;
            }
            Node cur = root;
            for (int i = 0; i < word.length(); i++) {
                cur = cur.next.computeIfAbsent(word.charAt(i), k -> new Node());
            }
            if (cur.word == null) {
                cur.word = raw;
            }
        }

        // 2. BFS 构建失配指针与输出
        Queue<Node> queue = new ArrayDeque<>();
        for (Node child : root.next.values()) {
            child.fail = root;
            child.output = child.word;
            queue.add(child);
        }
        while (!queue.isEmpty()) {
            Node cur = queue.poll();
            for (Map.Entry<Character, Node> entry : cur.next.entrySet()) {
                char c = entry.getKey();
                Node child = entry.getValue();

                Node f = cur.fail;
                while (f != null && !f.next.containsKey(c)) {
                    f = f.fail;
                }
                child.fail = f == null ? root : f.next.get(c);
                child.output = child.word != null ? child.word : child.fail.output;
                queue.add(child);
            }
        }
        return root;
    }

    /**
     * 文本归一化：全角转半角（NFKC）、去除空白/控制/零宽字符、转小写。
     * 词库与待检测文本使用同一套归一化规则，保证匹配一致。
     */
    private static String normalize(String text) {
        String nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC);
        StringBuilder sb = new StringBuilder(nfkc.length());
        for (int i = 0; i < nfkc.length(); i++) {
            char c = nfkc.charAt(i);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)
                    || Character.isISOControl(c) || Character.getType(c) == Character.FORMAT) {
                continue;
            }
            sb.append(c);
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    /**
     * 检测文本是否包含敏感词。
     *
     * @return 命中的第一个敏感词；无命中返回 null
     */
    public static String hit(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return null;
        }

        Node state = ROOT;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            while (state != ROOT && !state.next.containsKey(c)) {
                state = state.fail;
            }
            Node next = state.next.get(c);
            state = next != null ? next : ROOT;
            if (state.output != null) {
                return state.output;
            }
        }
        return null;
    }
}
