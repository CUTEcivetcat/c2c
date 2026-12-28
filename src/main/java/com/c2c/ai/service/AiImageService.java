package com.c2c.ai.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.c2c.common.exception.BusinessException;
import com.c2c.product.service.UploadOwnershipService;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.system.service.SysConfigService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * AI 辅助发布图片安全读取：只读取当前用户上传、位于受控上传目录内的图片。
 *
 * <p>安全约束（FR-P02）：
 * <ul>
 *   <li>只接受本站上传地址前缀（如 /files/...），拒绝 http(s)/file/data 等任意 URL，防 SSRF；</li>
 *   <li>拒绝 `..`、反斜杠、编码字符等，解析后再次校验规范路径位于上传根目录内，防路径穿越；</li>
 *   <li>校验图片归属（当前用户上传或本人商品图片）；</li>
 *   <li>按文件内容魔数检测真实 MIME（JPEG/PNG/GIF/WebP/BMP），不信任扩展名；</li>
 *   <li>限制单次图片数量与单张图片体积，读取字节后交给模型，避免模型端回源拉取。</li>
 * </ul>
 */
@Slf4j
@Service
public class AiImageService {

    /** 单次最多图片数硬上限（需求 1~6 张） */
    public static final int HARD_MAX_IMAGES = 6;

    /** 单张图片像素总额默认上限（防超大图/解压炸弹） */
    static final int DEFAULT_MAX_IMAGE_PIXELS = 25_000_000;

    /** 送模型前长边默认压缩上限（像素；0 = 不压缩） */
    static final int DEFAULT_MAX_IMAGE_EDGE = 2048;

    private static final int HARD_MAX_IMAGE_PIXELS = 100_000_000;
    private static final int HARD_MAX_IMAGE_EDGE = 8192;

    /** 允许的图片地址字符集（上传文件名由系统生成，仅含字母数字与常见符号） */
    private static final Pattern SAFE_RELATIVE = Pattern.compile("^[A-Za-z0-9/_.-]+$");

    private final UploadOwnershipService ownershipService;
    private final SysConfigService sysConfigService;
    private final String uploadRoot;
    private final String uploadUrlPrefix;
    private final String publicBaseUrl;

    public AiImageService(UploadOwnershipService ownershipService,
                          SysConfigService sysConfigService,
                          @Value("${app.upload-root:./uploads}") String uploadRoot,
                          @Value("${app.upload-url-prefix:/files}") String uploadUrlPrefix,
                          @Value("${app.public-base-url:}") String publicBaseUrl) {
        this.ownershipService = ownershipService;
        this.sysConfigService = sysConfigService;
        this.uploadRoot = uploadRoot;
        this.uploadUrlPrefix = uploadUrlPrefix;
        this.publicBaseUrl = publicBaseUrl;
    }

    /**
     * 轻量探测：只校验地址、归属、文件存在/大小并提取文件元数据指纹，
     * 不读取图片内容、不计算内容哈希，用于缓存命中的快速路径（P1-2）。
     */
    public ImageProbe probeImages(Long userId, List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            throw new BusinessException("请先上传商品图片");
        }
        int maxImages = maxImages();
        if (urls.size() > maxImages) {
            throw new BusinessException("一次最多支持 " + maxImages + " 张图片");
        }
        int maxMb = maxImageMb();
        long maxBytes = (long) maxMb * 1024 * 1024;
        List<String> normalized = new ArrayList<>();
        StringBuilder meta = new StringBuilder();
        for (String rawUrl : urls) {
            String url = normalizeUrl(rawUrl);
            requireOwned(userId, url);
            File file = resolveSafeFile(url);
            if (!file.isFile()) {
                throw new BusinessException("图片不存在或已失效，请重新上传");
            }
            long length = file.length();
            if (length <= 0) {
                throw new BusinessException("图片内容为空");
            }
            if (length > maxBytes) {
                throw new BusinessException("单张图片大小不能超过 " + maxMb + "MB");
            }
            normalized.add(url);
            meta.append(url).append('#').append(length).append('#').append(file.lastModified()).append('|');
        }
        return new ImageProbe(normalized, DigestUtil.sha256Hex(meta.toString()));
    }

    /**
     * 读取并校验图片（1~max 张）。
     *
     * @param userId 当前登录用户
     * @param urls   图片地址（本站上传地址）
     */
    public SafeImageSet loadImages(Long userId, List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            throw new BusinessException("请先上传商品图片");
        }
        int maxImages = maxImages();
        if (urls.size() > maxImages) {
            throw new BusinessException("一次最多支持 " + maxImages + " 张图片");
        }
        int maxMb = maxImageMb();
        long maxBytes = (long) maxMb * 1024 * 1024;
        int maxPixels = maxImagePixels();
        int maxEdge = maxImageEdge();

        List<SafeImage> images = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        for (String rawUrl : urls) {
            String url = normalizeUrl(rawUrl);
            requireOwned(userId, url);
            File file = resolveSafeFile(url);
            if (!file.isFile()) {
                throw new BusinessException("图片不存在或已失效，请重新上传");
            }
            long length = file.length();
            if (length <= 0) {
                throw new BusinessException("图片内容为空");
            }
            if (length > maxBytes) {
                throw new BusinessException("单张图片大小不能超过 " + maxMb + "MB");
            }
            byte[] bytes;
            try {
                bytes = Files.readAllBytes(file.toPath());
            } catch (IOException e) {
                log.warn("读取上传图片失败: {}", file.getAbsolutePath(), e);
                throw new BusinessException("图片读取失败，请重新上传");
            }
            String mime = detectMime(bytes);
            if (mime == null) {
                throw new BusinessException("图片格式不支持或文件内容非法（仅支持 JPEG/PNG/GIF/WebP/BMP）");
            }
            int[] dims = readDimensions(bytes, mime);
            if (dims == null || dims[0] <= 0 || dims[1] <= 0) {
                throw new BusinessException("图片内容损坏或无法解析，请重新上传");
            }
            long pixels = (long) dims[0] * dims[1];
            if (pixels > maxPixels) {
                throw new BusinessException("图片像素尺寸过大（" + dims[0] + "×" + dims[1]
                        + "），最多支持 " + maxPixels + " 像素，请压缩后上传");
            }
            // 内容指纹始终基于原始上传文件，保证同一图片缓存稳定
            String sha256 = DigestUtil.sha256Hex(bytes);
            byte[] modelBytes = bytes;
            String modelMime = mime;
            if (maxEdge > 0 && (dims[0] > maxEdge || dims[1] > maxEdge)) {
                if ("image/webp".equals(mime)) {
                    throw new BusinessException("WebP 图片长边不能超过 " + maxEdge + " 像素，请压缩后上传");
                }
                byte[] compressed = compress(bytes, mime, dims[0], dims[1], maxEdge);
                if (compressed == null) {
                    throw new BusinessException("图片压缩失败，请压缩后重新上传");
                }
                modelBytes = compressed;
                modelMime = "image/jpeg".equals(mime) ? "image/jpeg" : "image/png";
            }
            images.add(new SafeImage(url, modelBytes, modelMime, sha256));
            hashes.add(sha256);
        }
        // 多图按顺序拼接后再哈希，作为缓存键与日志指纹
        String combinedHash = DigestUtil.sha256Hex(String.join("|", hashes));
        return new SafeImageSet(images, combinedHash);
    }

    /** 校验地址：必须是本站上传前缀的相对地址，禁止任意 URL / 路径穿越字符 */
    String normalizeUrl(String rawUrl) {
        String url = StrUtil.trim(rawUrl);
        if (StrUtil.isBlank(url)) {
            throw new BusinessException("图片地址不能为空");
        }
        if (url.length() > 500) {
            throw new BusinessException("图片地址过长");
        }
        // 仅接受以固定上传前缀开头的站内地址；http/https/file/data/ftp 等一律拒绝（防 SSRF）
        String prefix = uploadUrlPrefix.endsWith("/") ? uploadUrlPrefix.substring(0, uploadUrlPrefix.length() - 1)
                : uploadUrlPrefix;
        if (!url.startsWith(prefix + "/")) {
            throw new BusinessException("仅支持使用本平台上传的商品图片");
        }
        // 若配置了对外域名，也允许完整站内 URL（只取路径部分再校验），但不允许其他主机
        String pathPart = url;
        if (StrUtil.isNotBlank(publicBaseUrl) && url.startsWith(publicBaseUrl.trim())) {
            pathPart = url.substring(publicBaseUrl.trim().length());
        }
        if (!pathPart.startsWith(prefix + "/")) {
            throw new BusinessException("仅支持使用本平台上传的商品图片");
        }
        String relative = pathPart.substring(prefix.length());
        if (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        if (StrUtil.isBlank(relative) || relative.contains("..") || relative.contains("\\")
                || relative.contains(":") || relative.contains("?") || relative.contains("#")
                || !SAFE_RELATIVE.matcher(relative).matches()) {
            throw new BusinessException("图片地址非法");
        }
        return pathPart;
    }

    /** 解析到上传根目录内的真实文件；再次用规范路径校验前缀，防止穿越 */
    File resolveSafeFile(String urlPath) {
        String prefix = uploadUrlPrefix.endsWith("/") ? uploadUrlPrefix.substring(0, uploadUrlPrefix.length() - 1)
                : uploadUrlPrefix;
        String relative = urlPath.substring(prefix.length());
        if (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        try {
            File root = new File(uploadRoot).getCanonicalFile();
            File target = new File(root, relative).getCanonicalFile();
            if (!target.getPath().startsWith(root.getPath() + File.separator)) {
                throw new BusinessException("图片地址非法");
            }
            return target;
        } catch (IOException e) {
            throw new BusinessException("图片地址非法");
        }
    }

    private void requireOwned(Long userId, String url) {
        if (!ownershipService.isOwner(userId, url)) {
            throw new BusinessException("无权使用该图片（仅支持使用当前用户上传的图片）");
        }
    }

    private int maxImages() {
        int configured = sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGES, HARD_MAX_IMAGES);
        if (configured < 1) {
            configured = 1;
        }
        return Math.min(configured, HARD_MAX_IMAGES);
    }

    private int maxImageMb() {
        int configured = sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGE_MB, 10);
        if (configured < 1) {
            configured = 1;
        }
        return Math.min(configured, 20);
    }

    private int maxImagePixels() {
        int configured = sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGE_PIXELS,
                DEFAULT_MAX_IMAGE_PIXELS);
        if (configured < 1) {
            configured = DEFAULT_MAX_IMAGE_PIXELS;
        }
        return Math.min(configured, HARD_MAX_IMAGE_PIXELS);
    }

    private int maxImageEdge() {
        int configured = sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGE_EDGE,
                DEFAULT_MAX_IMAGE_EDGE);
        if (configured < 0) {
            configured = DEFAULT_MAX_IMAGE_EDGE;
        }
        return Math.min(configured, HARD_MAX_IMAGE_EDGE);
    }

    /**
     * 解析图片像素尺寸（仅解析头部，不整图解码，先于压缩/模型调用拦截超大图与解压炸弹）。
     */
    static int[] readDimensions(byte[] b, String mime) {
        if (b == null || mime == null) {
            return null;
        }
        switch (mime) {
            case "image/png": {
                if (b.length < 24) return null;
                return new int[]{u32be(b, 16), u32be(b, 20)};
            }
            case "image/gif": {
                if (b.length < 10) return null;
                return new int[]{u16le(b, 6), u16le(b, 8)};
            }
            case "image/bmp": {
                if (b.length < 26) return null;
                int w = (int) u32le(b, 18);
                int h = Math.abs((int) u32le(b, 22));
                return new int[]{w, h};
            }
            case "image/jpeg": {
                int i = 2;
                while (i + 3 < b.length) {
                    if ((b[i] & 0xFF) != 0xFF) {
                        i++;
                        continue;
                    }
                    while (i < b.length && (b[i] & 0xFF) == 0xFF) {
                        i++;
                    }
                    if (i >= b.length) {
                        break;
                    }
                    int marker = b[i] & 0xFF;
                    i++;
                    if (marker == 0xD9 || marker == 0xDA) {
                        break;
                    }
                    if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7)) {
                        continue;
                    }
                    if (i + 2 > b.length) {
                        break;
                    }
                    int segLen = u16be(b, i);
                    if (segLen < 2 || i + segLen > b.length) {
                        break;
                    }
                    boolean sof = marker >= 0xC0 && marker <= 0xCF
                            && marker != 0xC4 && marker != 0xC8 && marker != 0xCC;
                    if (sof) {
                        if (i + 7 > b.length) {
                            return null;
                        }
                        int h = u16be(b, i + 3);
                        int w = u16be(b, i + 5);
                        return new int[]{w, h};
                    }
                    i += segLen;
                }
                return null;
            }
            case "image/webp": {
                if (b.length < 16) return null;
                String chunk = new String(b, 12, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
                if ("VP8 ".equals(chunk)) {
                    if (b.length < 30) return null;
                    int w = u16le(b, 26) & 0x3FFF;
                    int h = u16le(b, 28) & 0x3FFF;
                    return new int[]{w, h};
                }
                if ("VP8L".equals(chunk)) {
                    if (b.length < 25) return null;
                    int bits = (b[21] & 0xFF) | ((b[22] & 0xFF) << 8)
                            | ((b[23] & 0xFF) << 16) | ((b[24] & 0xFF) << 24);
                    int w = (bits & 0x3FFF) + 1;
                    int h = ((bits >> 14) & 0x3FFF) + 1;
                    return new int[]{w, h};
                }
                if ("VP8X".equals(chunk)) {
                    if (b.length < 30) return null;
                    int w = ((b[24] & 0xFF) | ((b[25] & 0xFF) << 8) | ((b[26] & 0xFF) << 16)) + 1;
                    int h = ((b[27] & 0xFF) | ((b[28] & 0xFF) << 8) | ((b[29] & 0xFF) << 16)) + 1;
                    return new int[]{w, h};
                }
                return null;
            }
            default:
                return null;
        }
    }

    /** 按长边上限等比缩放并重新编码（JPEG→JPEG，其余→PNG）；失败返回 null */
    private byte[] compress(byte[] original, String mime, int width, int height, int maxEdge) {
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(original));
            if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) {
                return null;
            }
            double scale = (double) maxEdge / Math.max(width, height);
            int tw = Math.max(1, (int) Math.round(width * scale));
            int th = Math.max(1, (int) Math.round(height * scale));
            boolean jpeg = "image/jpeg".equals(mime);
            BufferedImage dst = new BufferedImage(tw, th,
                    jpeg ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = dst.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (jpeg) {
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, tw, th);
                }
                g.drawImage(src, 0, 0, tw, th, null);
            } finally {
                g.dispose();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(dst, jpeg ? "jpg" : "png", out)) {
                return null;
            }
            byte[] result = out.toByteArray();
            return result.length > 0 ? result : null;
        } catch (Exception e) {
            log.warn("图片压缩失败: {}", e.getMessage());
            return null;
        }
    }

    private static int u16be(byte[] b, int off) {
        return ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
    }

    private static int u16le(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
    }

    private static int u32be(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
    }

    private static long u32le(byte[] b, int off) {
        return (b[off] & 0xFFL) | ((b[off + 1] & 0xFFL) << 8)
                | ((b[off + 2] & 0xFFL) << 16) | ((b[off + 3] & 0xFFL) << 24);
    }

    /**
     * 按文件魔数检测真实 MIME；不支持的类型返回 null。
     */
    public static String detectMime(byte[] b) {
        if (b == null || b.length < 3) {
            return null;
        }
        // JPEG: FF D8 FF
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "image/png";
        }
        // GIF87a / GIF89a
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return "image/gif";
        }
        // WebP: RIFF....WEBP
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        // BMP: BM
        if (b.length >= 2 && b[0] == 'B' && b[1] == 'M') {
            return "image/bmp";
        }
        return null;
    }

    /** 已校验的安全图片 */
    @Getter
    public static class SafeImage {
        private final String url;
        private final byte[] bytes;
        private final String mimeType;
        private final String sha256;

        public SafeImage(String url, byte[] bytes, String mimeType, String sha256) {
            this.url = url;
            this.bytes = bytes;
            this.mimeType = mimeType;
            this.sha256 = sha256;
        }
    }

    /** 多图集合与合并指纹 */
    @Getter
    public static class SafeImageSet {
        private final List<SafeImage> images;
        private final String hash;

        public SafeImageSet(List<SafeImage> images, String hash) {
            this.images = images;
            this.hash = hash;
        }
    }

    /** 轻量图片探测结果（不含图片内容，用于缓存快速路径） */
    @Getter
    public static class ImageProbe {
        private final List<String> urls;
        private final String metadataHash;

        public ImageProbe(List<String> urls, String metadataHash) {
            this.urls = urls;
            this.metadataHash = metadataHash;
        }

        public int getImageCount() {
            return urls == null ? 0 : urls.size();
        }
    }
}
