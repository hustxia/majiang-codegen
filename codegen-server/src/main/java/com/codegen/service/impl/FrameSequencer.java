package com.codegen.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

/**
 * V10.9 视觉交付帧编排内核：纯逻辑（无 Spring / 无 DB），可单测。
 *
 * <p>把「页面流转步骤」转成可复现的关键帧序列：稳定态帧摘要（SHA-256）、帧清单规范化摘要、回归签名、基线比对、可复现判定。
 * 不实际编码 MP4、不引入外部渲染服务（符合 N3）；帧摘要口径固定可复现（固定前缀 + 帧序号 + 页面 + 描述）。
 */
public final class FrameSequencer {

    private FrameSequencer() {}

    /** 演示步骤 */
    public record Step(String page, String description) {}

    /** 关键帧 */
    public record Frame(int frameNo, String page, String description, String digest) {}

    /** 签名结果 */
    public record Signature(String algo, String manifestDigest, String signature) {}

    /** 比对差异 */
    public record Diff(int frameNo, String baselineDigest, String currentDigest) {}

    /** 渲染结果 */
    public record RenderResult(List<Frame> frames, String manifestDigest, Signature signature,
                               List<Diff> diffs, int diffFrames, boolean reproducible) {}

    /** SHA-256 十六进制（小写） */
    public static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /**
     * 稳定态帧摘要口径：{@code sha256(seed + "-frame-" + no + ":" + page + ":" + description)}。
     * seed 固定即可复现（如 "v10.9-baseline"）；同输入两次调用结果完全一致。
     */
    public static String frameDigest(String seed, int frameNo, String page, String description) {
        return sha256(seed + "-frame-" + frameNo + ":" + nz(page) + ":" + nz(description));
    }

    /** 帧清单规范化摘要：按帧序拼 "no:digest"，用 | 连接后 sha256 */
    public static String manifestDigest(List<Frame> frames) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < frames.size(); i++) {
            if (i > 0) sb.append('|');
            Frame f = frames.get(i);
            sb.append(f.frameNo()).append(':').append(f.digest());
        }
        return sha256(sb.toString());
    }

    /** 回归签名：algo=SHA-256，signature = "SHA-256:" + manifestDigest */
    public static Signature sign(String manifestDigest) {
        return new Signature("SHA-256", manifestDigest, "SHA-256:" + manifestDigest);
    }

    /** 验签：重算清单摘要并与存储签名比对 */
    public static boolean verify(String manifestDigest, String storedSignature) {
        return ("SHA-256:" + manifestDigest).equals(storedSignature);
    }

    /**
     * 渲染：步骤 → 帧序列 → 清单摘要 → 签名；可传基线帧列表做逐帧比对；可传第二次渲染的种子验证可复现。
     */
    public static RenderResult render(List<Step> steps, String seed, List<Frame> baseline, boolean doubleRender) {
        if (steps == null || steps.isEmpty()) {
            throw new IllegalArgumentException("演示步骤不能为空");
        }
        List<Frame> frames = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            frames.add(new Frame(i + 1, s.page(), s.description(), frameDigest(seed, i + 1, s.page(), s.description())));
        }
        boolean reproducible = true;
        if (doubleRender) {
            // 第二次同口径渲染，逐帧比对摘要
            for (int i = 0; i < steps.size(); i++) {
                Step s = steps.get(i);
                String again = frameDigest(seed, i + 1, s.page(), s.description());
                if (!again.equals(frames.get(i).digest())) { reproducible = false; break; }
            }
        }
        List<Diff> diffs = new ArrayList<>();
        if (baseline != null) {
            for (Frame f : frames) {
                if (f.frameNo() <= baseline.size()) {
                    String bd = baseline.get(f.frameNo() - 1).digest();
                    if (!bd.equals(f.digest())) diffs.add(new Diff(f.frameNo(), bd, f.digest()));
                } else {
                    diffs.add(new Diff(f.frameNo(), "", f.digest()));
                }
            }
        }
        String md = manifestDigest(frames);
        return new RenderResult(frames, md, sign(md), diffs, diffs.size(), reproducible);
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
