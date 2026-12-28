package com.c2c.ai.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.c2c.common.exception.BusinessException;
import com.c2c.product.service.UploadOwnershipService;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.system.service.SysConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * AI 图片安全读取单测：路径穿越、SSRF、归属校验、真实 MIME 魔数、数量限制、多图指纹。
 */
class AiImageServiceTest {

    @TempDir
    Path tempDir;

    private UploadOwnershipService ownership;
    private SysConfigService sysConfig;
    private AiImageService service;

    private static final byte[] PNG_MAGIC = new byte[]{
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};
    private static final byte[] JPEG_MAGIC = new byte[]{
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3, 4};
    private byte[] pngBytes;
    private byte[] jpgBytes;

    @BeforeEach
    void setUp() throws Exception {
        ownership = mock(UploadOwnershipService.class);
        sysConfig = mock(SysConfigService.class);
        lenient().when(sysConfig.getInt(eq(SysConfigKey.AI_PUBLISH_MAX_IMAGES), anyInt())).thenReturn(6);
        lenient().when(sysConfig.getInt(eq(SysConfigKey.AI_PUBLISH_MAX_IMAGE_MB), anyInt())).thenReturn(10);
        lenient().when(sysConfig.getInt(eq(SysConfigKey.AI_PUBLISH_MAX_IMAGE_PIXELS), anyInt())).thenReturn(25_000_000);
        lenient().when(sysConfig.getInt(eq(SysConfigKey.AI_PUBLISH_MAX_IMAGE_EDGE), anyInt())).thenReturn(2048);
        lenient().when(ownership.isOwner(any(), anyString())).thenReturn(true);
        service = new AiImageService(ownership, sysConfig, tempDir.toString(), "/files", "");
        pngBytes = makeImage("png", 32, 24);
        jpgBytes = makeImage("jpg", 32, 24);
        writeFile("2026/12/27/a.png", pngBytes);
        writeFile("2026/12/27/b.jpg", jpgBytes);
    }

    private static byte[] makeImage(String format, int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(200, 120, 40));
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    private void writeFile(String relative, byte[] bytes) throws Exception {
        Path p = tempDir.resolve(relative);
        Files.createDirectories(p.getParent());
        Files.write(p, bytes);
    }

    @Test
    void detectMime_byMagicBytes() {
        assertEquals("image/png", AiImageService.detectMime(PNG_MAGIC));
        assertEquals("image/jpeg", AiImageService.detectMime(JPEG_MAGIC));
        assertEquals("image/gif", AiImageService.detectMime("GIF89a.....x".getBytes(StandardCharsets.ISO_8859_1)));
        assertEquals("image/webp", AiImageService.detectMime("RIFF1234WEBPxx".getBytes(StandardCharsets.ISO_8859_1)));
        assertEquals("image/bmp", AiImageService.detectMime("BM123".getBytes(StandardCharsets.ISO_8859_1)));
        assertNull(AiImageService.detectMime("not an image".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void loadImages_validPng_returnsRealMimeDimensionsAndHash() {
        assertArrayEquals(new int[]{32, 24}, AiImageService.readDimensions(pngBytes, "image/png"));
        assertArrayEquals(new int[]{32, 24}, AiImageService.readDimensions(jpgBytes, "image/jpeg"));
        AiImageService.SafeImageSet set = service.loadImages(1L, List.of("/files/2026/12/27/a.png"));
        assertEquals(1, set.getImages().size());
        assertEquals("image/png", set.getImages().get(0).getMimeType());
        assertEquals(64, set.getHash().length());
        assertArrayEquals(pngBytes, set.getImages().get(0).getBytes());
        assertEquals(DigestUtil.sha256Hex(pngBytes), set.getImages().get(0).getSha256());
    }

    @Test
    void loadImages_largeImage_downscaledBeforeModelInput() throws Exception {
        when(sysConfig.getInt(eq(SysConfigKey.AI_PUBLISH_MAX_IMAGE_EDGE), anyInt())).thenReturn(100);
        byte[] large = makeImage("png", 300, 150);
        writeFile("2026/12/27/large.png", large);

        AiImageService.SafeImage img = service.loadImages(1L, List.of("/files/2026/12/27/large.png"))
                .getImages().get(0);

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(img.getBytes()));
        assertNotNull(decoded);
        assertEquals(100, decoded.getWidth());
        assertEquals(50, decoded.getHeight());
        assertEquals("image/png", img.getMimeType());
        // 内容指纹仍基于原始上传文件
        assertEquals(DigestUtil.sha256Hex(large), img.getSha256());
        assertTrue(img.getBytes().length != large.length);
    }

    @Test
    void loadImages_exceedsPixelLimit_rejected() throws Exception {
        when(sysConfig.getInt(eq(SysConfigKey.AI_PUBLISH_MAX_IMAGE_PIXELS), anyInt())).thenReturn(100);
        BusinessException e = assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/2026/12/27/a.png")));
        assertTrue(e.getMessage().contains("像素尺寸过大"));
    }

    @Test
    void loadImages_truncatedHeader_rejected() throws Exception {
        writeFile("2026/12/27/broken.png", new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4});
        BusinessException e = assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/2026/12/27/broken.png")));
        assertTrue(e.getMessage().contains("损坏或无法解析"));
    }

    @Test
    void probeImages_returnsMetadataHashWithoutReadingContent() throws Exception {
        // 即使内容不是合法图片，探测也只校验文件元数据，供缓存快速路径使用
        writeFile("2026/12/27/probe.png", new byte[]{1, 2, 3});
        AiImageService.ImageProbe probe = service.probeImages(1L,
                List.of("/files/2026/12/27/probe.png"));
        assertEquals(1, probe.getImageCount());
        assertEquals(List.of("/files/2026/12/27/probe.png"), probe.getUrls());
        assertEquals(64, probe.getMetadataHash().length());
    }

    @Test
    void loadImages_remoteAndFileUrls_rejected() {
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("http://127.0.0.1:8080/files/a.png")));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("https://evil.example.com/a.jpg")));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("file:///etc/passwd")));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("data:image/png;base64,AAAA")));
    }

    @Test
    void loadImages_pathTraversal_rejected() {
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/../secret.png")));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/2026/../../etc/passwd")));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/..%2Fsecret.png")));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/a\\b.png")));
    }

    @Test
    void loadImages_fakeExtensionOrContent_rejected() throws Exception {
        writeFile("2026/12/27/fake.jpg", "<?php echo 1; ?>".getBytes(StandardCharsets.UTF_8));
        assertThrows(BusinessException.class, () ->
                service.loadImages(1L, List.of("/files/2026/12/27/fake.jpg")));
    }

    @Test
    void loadImages_notOwner_rejected() {
        when(ownership.isOwner(eq(2L), anyString())).thenReturn(false);
        assertThrows(BusinessException.class, () ->
                service.loadImages(2L, List.of("/files/2026/12/27/a.png")));
    }

    @Test
    void loadImages_tooManyImages_rejected() {
        List<String> urls = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            urls.add("/files/2026/12/27/a.png");
        }
        BusinessException e = assertThrows(BusinessException.class, () -> service.loadImages(1L, urls));
        assertTrue(e.getMessage().contains("最多支持 6 张"));
    }

    @Test
    void loadImages_multiImageHashDependsOnOrder() {
        String h1 = service.loadImages(1L, List.of("/files/2026/12/27/a.png", "/files/2026/12/27/b.jpg")).getHash();
        String h2 = service.loadImages(1L, List.of("/files/2026/12/27/b.jpg", "/files/2026/12/27/a.png")).getHash();
        assertNotEquals(h1, h2);
    }
}
