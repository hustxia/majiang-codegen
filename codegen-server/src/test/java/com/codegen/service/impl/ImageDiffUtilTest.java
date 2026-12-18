package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** V9.29 视觉回归：像素差异率 + SHA-256。用临时目录生成真实 PNG，无外部依赖。 */
class ImageDiffUtilTest {

    @TempDir Path tmp;

    private File png(String name, int w, int h, int rgb) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setRGB(x, y, rgb);
        File f = tmp.resolve(name).toFile();
        ImageIO.write(img, "png", f);
        return f;
    }

    @Test
    @DisplayName("相同图片差异率=0")
    void identical() throws Exception {
        File a = png("a.png", 120, 80, 0x336699);
        File b = png("b.png", 120, 80, 0x336699);
        assertEquals(0.0, ImageDiffUtil.diffRate(a, b), 1e-9);
    }

    @Test
    @DisplayName("完全不同颜色差异率=1")
    void totallyDifferent() throws Exception {
        File a = png("a.png", 120, 80, 0x000000);
        File b = png("b.png", 120, 80, 0xFFFFFF);
        assertEquals(1.0, ImageDiffUtil.diffRate(a, b), 1e-9);
    }

    @Test
    @DisplayName("局部差异：1/16 区域变色，差异率 < 0.15")
    void partialDiff() throws Exception {
        int w = 160, h = 160;
        BufferedImage a = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            a.setRGB(x, y, 0xFFFFFF);
            b.setRGB(x, y, 0xFFFFFF);
        }
        // 40x40 = 1/16 区域变黑
        for (int y = 0; y < 40; y++) for (int x = 0; x < 40; x++) b.setRGB(x, y, 0x000000);
        File fa = tmp.resolve("pa.png").toFile();
        File fb = tmp.resolve("pb.png").toFile();
        ImageIO.write(a, "png", fa);
        ImageIO.write(b, "png", fb);
        double rate = ImageDiffUtil.diffRate(fa, fb);
        assertTrue(rate > 0.05 && rate < 0.15, "局部差异率应在 0.05~0.15，实际 " + rate);
    }

    @Test
    @DisplayName("尺寸差异超过20%直接判1.0")
    void sizeMismatch() throws Exception {
        File a = png("a.png", 100, 100, 0x336699);
        File b = png("b.png", 200, 100, 0x336699); // 宽度翻倍
        assertEquals(1.0, ImageDiffUtil.diffRate(a, b), 1e-9);
    }

    @Test
    @DisplayName("SHA-256：相同内容相同hash，不同内容不同hash，长度64")
    void sha256() throws Exception {
        File a = png("a.png", 40, 40, 0x112233);
        File b = png("b.png", 40, 40, 0x112233);
        File c = png("c.png", 40, 40, 0x445566);
        String ha = ImageDiffUtil.sha256(a);
        assertEquals(ha, ImageDiffUtil.sha256(b));
        assertEquals(64, ha.length());
        assertNotEquals(ha, ImageDiffUtil.sha256(c));
    }
}
