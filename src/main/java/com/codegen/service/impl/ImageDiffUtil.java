package com.codegen.service.impl;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.imageio.ImageIO;

/**
 * 视觉回归图像工具（V9.29）：PNG 像素采样差异率 + SHA-256 hash。
 *
 * <p>用 JDK 自带 java.awt.image（java.desktop 模块），无第三方依赖。
 * headless 环境需在 JVM 加 -Djava.awt.headless=true（Spring Boot 默认已处理）。
 * 采用等距采样（步长避免全图逐像素，1440x900 取 ~1/16 采样点），只比对可见 RGB。
 */
public final class ImageDiffUtil {

    /** 采样步长：每隔 sampleStep 个像素取一个点 */
    private static final int SAMPLE_STEP = 4;

    private ImageDiffUtil() {}

    /**
     * 计算两张图片的采样像素差异率（0~1）。
     *
     * <p>算法：把两图缩放到相同尺寸（取最小宽高避免拉伸失真），等距采样每个点，
     * 若 RGB 任一通道绝对差 > 阈值(24) 视为差异点。尺寸差异超过 20% 直接判 1.0（崩坏）。
     *
     * @return 差异率 0~1
     */
    public static double diffRate(File current, File baseline) throws Exception {
        BufferedImage a = ImageIO.read(current);
        BufferedImage b = ImageIO.read(baseline);
        if (a == null || b == null) throw new IllegalArgumentException("图片无法读取: " + (a == null ? current : baseline));

        // 尺寸差异显著 → 直接判全差异（布局崩坏的典型信号）
        double wRatio = (double) a.getWidth() / b.getWidth();
        double hRatio = (double) a.getHeight() / b.getHeight();
        if (wRatio < 0.8 || wRatio > 1.25 || hRatio < 0.8 || hRatio > 1.25) {
            return 1.0;
        }

        int w = Math.min(a.getWidth(), b.getWidth());
        int h = Math.min(a.getHeight(), b.getHeight());
        int total = 0;
        int diff = 0;
        for (int y = 0; y < h; y += SAMPLE_STEP) {
            for (int x = 0; x < w; x += SAMPLE_STEP) {
                total++;
                int ca = a.getRGB(x, y);
                int cb = b.getRGB(x, y);
                if (channelDiff(ca, cb, 16) > 24
                        || channelDiff(ca, cb, 8) > 24
                        || channelDiff(ca, cb, 0) > 24) {
                    diff++;
                }
            }
        }
        return total == 0 ? 0.0 : (double) diff / total;
    }

    private static int channelDiff(int argbA, int argbB, int shift) {
        int a = (argbA >> shift) & 0xFF;
        int b = (argbB >> shift) & 0xFF;
        return Math.abs(a - b);
    }

    /** 文件 SHA-256（小写十六进制），用于基线快速相等判断 */
    public static String sha256(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
        }
        return HexFormat.of().formatHex(md.digest());
    }
}
